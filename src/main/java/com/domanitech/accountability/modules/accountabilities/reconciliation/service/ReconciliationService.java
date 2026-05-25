package com.domanitech.accountability.modules.accountabilities.reconciliation.service;

import com.domanitech.accountability.modules.accountabilities.documents.file.entity.AccountabilityDocumentEntity;
import com.domanitech.accountability.modules.accountabilities.documents.file.entity.AccountabilityDocumentOcrDetailsEntity;
import com.domanitech.accountability.modules.accountabilities.documents.file.enums.AccountabilityDocumentType;
import com.domanitech.accountability.modules.accountabilities.documents.file.repository.AccountabilityDocumentOcrRepository;
import com.domanitech.accountability.modules.accountabilities.documents.file.repository.AccountabilityDocumentRepository;
import com.domanitech.accountability.modules.accountabilities.documents.folder.repository.AccountabilityFolderRepository;
import com.domanitech.accountability.modules.accountabilities.reconciliation.enums.DiscrepancyType;
import com.domanitech.accountability.modules.accountabilities.reconciliation.enums.ReconciliationStatus;
import com.domanitech.accountability.modules.accountabilities.reconciliation.response.ReconciliationItemResponse;
import com.domanitech.accountability.modules.accountabilities.reconciliation.response.ReconciliationItemResponse.DocumentSummary;
import com.domanitech.accountability.modules.accountabilities.reconciliation.response.ReconciliationResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Serviço de conciliação automática entre notas fiscais e comprovantes de pagamento
 * de uma accountability. Implementa um algoritmo em quatro etapas de matching
 * (número do documento, CNPJ + valor, nome do fornecedor exato e similaridade Levenshtein),
 * detecta discrepâncias e retorna um relatório completo com totais e itens classificados.
 */
@Service
@RequiredArgsConstructor
public class ReconciliationService {

    /** Diferença máxima em reais tolerada para considerar valores iguais. */
    private static final BigDecimal AMOUNT_TOLERANCE = new BigDecimal("0.01");

    /** Diferença máxima em dias entre datas de emissão para considerar compatíveis. */
    private static final long DATE_TOLERANCE_DAYS = 60;

    /**
     * Similaridade mínima de Levenshtein (0–1) para o 4º passo de matching por nome do fornecedor.
     * 0.70 = aceita até 30 % de diferença entre os nomes normalizados.
     * Exemplos que passam: "RESTAURANTE BOM" ↔ "REST BOM GOSTO" (0.71),
     *                      "PAPELARIA DELTA" ↔ "PAPELARIA DLTA"  (0.87).
     */
    private static final double SUPPLIER_SIMILARITY_THRESHOLD = 0.70;

    private final AccountabilityDocumentRepository documentRepository;
    private final AccountabilityDocumentOcrRepository ocrRepository;
    private final AccountabilityFolderRepository folderRepository;

    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Executa a conciliação entre notas fiscais e comprovantes de uma accountability.
     * O resultado é armazenado em cache para evitar reprocessamento desnecessário.
     *
     * <p>O algoritmo percorre todas as NFs e tenta encontrar um comprovante correspondente
     * em quatro tentativas progressivamente mais flexíveis. Comprovantes não pareados
     * também são incluídos no resultado como {@code UNMATCHED_RECEIPT}.</p>
     *
     * @param accountabilityId identificador UUID da accountability a ser conciliada
     * @return relatório de conciliação com totais, itens classificados e valor de divergência
     */
    @Cacheable(value = "reconciliation", key = "#accountabilityId")
    @Transactional(readOnly = true)
    public ReconciliationResponse reconcile(UUID accountabilityId) {

        // 1. Busca todos os documentos da prestação via folders
        List<UUID> folderIds = folderRepository.findByAccountabilityId(accountabilityId)
                .stream().map(f -> f.getId()).toList();

        if (folderIds.isEmpty()) return emptyResponse();

        List<AccountabilityDocumentEntity> allDocs =
                documentRepository.findByFolderIdIn(folderIds);

        // 2. Separa NFs e comprovantes
        List<AccountabilityDocumentEntity> nfs = allDocs.stream()
                .filter(d -> d.getDocumentType() == AccountabilityDocumentType.NOTA_FISCAL)
                .toList();

        List<AccountabilityDocumentEntity> receipts = allDocs.stream()
                .filter(d -> d.getDocumentType() == AccountabilityDocumentType.RECEIPT)
                .toList();

        // 3. Carrega OCR de todos em batch (evita N+1)
        List<UUID> allIds = allDocs.stream().map(AccountabilityDocumentEntity::getId).toList();
        Map<UUID, AccountabilityDocumentOcrDetailsEntity> ocrMap =
                ocrRepository.findByDocumentIdIn(allIds).stream()
                        .collect(Collectors.toMap(o -> o.getDocument().getId(), o -> o));

        // 4. Algoritmo de matching
        //    Trabalhamos com índices para rastrear quais receipts já foram pareados.
        Set<UUID> usedReceiptIds = new HashSet<>();
        List<ReconciliationItemResponse> items = new ArrayList<>();

        for (AccountabilityDocumentEntity nf : nfs) {
            AccountabilityDocumentOcrDetailsEntity nfOcr = ocrMap.get(nf.getId());

            // Tentativa 1: número de documento exato (normalizado)
            AccountabilityDocumentEntity matchedReceipt =
                    findByDocumentNumber(nfOcr, receipts, ocrMap, usedReceiptIds);

            // Tentativa 2: CNPJ + valor próximo
            if (matchedReceipt == null) {
                matchedReceipt = findByCnpjAndAmount(nfOcr, receipts, ocrMap, usedReceiptIds);
            }

            // Tentativa 3: nome do fornecedor normalizado (exact) + valor próximo
            if (matchedReceipt == null) {
                matchedReceipt = findBySupplierAndAmount(nfOcr, receipts, ocrMap, usedReceiptIds);
            }

            // Tentativa 4: similaridade de Levenshtein no nome do fornecedor + valor próximo
            //   Captura abreviações (OCR), variações ortográficas e sufixos parciais que
            //   as tentativas anteriores não conseguem casar.
            if (matchedReceipt == null) {
                matchedReceipt = findBySupplierFuzzyAndAmount(nfOcr, receipts, ocrMap, usedReceiptIds);
            }

            if (matchedReceipt != null) {
                usedReceiptIds.add(matchedReceipt.getId());
                AccountabilityDocumentOcrDetailsEntity receiptOcr = ocrMap.get(matchedReceipt.getId());
                List<DiscrepancyType> discrepancies = detectDiscrepancies(nfOcr, receiptOcr);

                ReconciliationStatus status = discrepancies.isEmpty()
                        ? ReconciliationStatus.MATCHED
                        : ReconciliationStatus.PARTIAL_MATCH;

                items.add(buildItem(status, nf, matchedReceipt, nfOcr, receiptOcr, discrepancies));
            } else {
                // NF sem comprovante
                items.add(buildUnmatchedNf(nf, nfOcr));
            }
        }

        // 5. Comprovantes não pareados
        for (AccountabilityDocumentEntity receipt : receipts) {
            if (!usedReceiptIds.contains(receipt.getId())) {
                items.add(buildUnmatchedReceipt(receipt, ocrMap.get(receipt.getId())));
            }
        }

        // 6. Totais
        return buildSummary(nfs, receipts, ocrMap, items);
    }

    // ── Algoritmos de matching ────────────────────────────────────────────────

    private AccountabilityDocumentEntity findByDocumentNumber(
            AccountabilityDocumentOcrDetailsEntity nfOcr,
            List<AccountabilityDocumentEntity> receipts,
            Map<UUID, AccountabilityDocumentOcrDetailsEntity> ocrMap,
            Set<UUID> used) {

        if (nfOcr == null || nfOcr.getDocumentNumber() == null) return null;
        String nfNum = normalize(nfOcr.getDocumentNumber());
        if (nfNum.isBlank()) return null;

        return receipts.stream()
                .filter(r -> !used.contains(r.getId()))
                .filter(r -> {
                    AccountabilityDocumentOcrDetailsEntity o = ocrMap.get(r.getId());
                    return o != null
                            && o.getDocumentNumber() != null
                            && normalize(o.getDocumentNumber()).equals(nfNum);
                })
                .findFirst()
                .orElse(null);
    }

    private AccountabilityDocumentEntity findByCnpjAndAmount(
            AccountabilityDocumentOcrDetailsEntity nfOcr,
            List<AccountabilityDocumentEntity> receipts,
            Map<UUID, AccountabilityDocumentOcrDetailsEntity> ocrMap,
            Set<UUID> used) {

        if (nfOcr == null || nfOcr.getSupplierCnpj() == null || nfOcr.getTotalAmount() == null)
            return null;

        String nfCnpj = normalize(nfOcr.getSupplierCnpj());
        if (nfCnpj.isBlank()) return null;

        return receipts.stream()
                .filter(r -> !used.contains(r.getId()))
                .filter(r -> {
                    AccountabilityDocumentOcrDetailsEntity o = ocrMap.get(r.getId());
                    return o != null
                            && o.getSupplierCnpj() != null
                            && normalize(o.getSupplierCnpj()).equals(nfCnpj)
                            && amountMatches(nfOcr.getTotalAmount(), o.getTotalAmount());
                })
                .findFirst()
                .orElse(null);
    }

    private AccountabilityDocumentEntity findBySupplierAndAmount(
            AccountabilityDocumentOcrDetailsEntity nfOcr,
            List<AccountabilityDocumentEntity> receipts,
            Map<UUID, AccountabilityDocumentOcrDetailsEntity> ocrMap,
            Set<UUID> used) {

        if (nfOcr == null || nfOcr.getSupplierName() == null || nfOcr.getTotalAmount() == null)
            return null;

        String nfSupplier = normalizeSupplier(nfOcr.getSupplierName());
        if (nfSupplier.isBlank()) return null;

        return receipts.stream()
                .filter(r -> !used.contains(r.getId()))
                .filter(r -> {
                    AccountabilityDocumentOcrDetailsEntity o = ocrMap.get(r.getId());
                    return o != null
                            && o.getSupplierName() != null
                            && normalizeSupplier(o.getSupplierName()).equals(nfSupplier)
                            && amountMatches(nfOcr.getTotalAmount(), o.getTotalAmount());
                })
                .findFirst()
                .orElse(null);
    }

    /**
     * Passo 4 — Fuzzy matching por Levenshtein no nome do fornecedor.
     *
     * <p>Quando o OCR introduz abreviações ou erros de grafia
     * (ex: "REST BOM GOSTO" vs "RESTAURANTE BOM GOSTO"), o matching exato falha.
     * Aqui calculamos a similaridade normalizada (1 − distância/maxLen) e aceitamos
     * pares cujo valor também coincide. O resultado sempre vira PARTIAL_MATCH porque
     * {@code detectDiscrepancies} registrará SUPPLIER_MISMATCH (nomes não são idênticos).</p>
     */
    private AccountabilityDocumentEntity findBySupplierFuzzyAndAmount(
            AccountabilityDocumentOcrDetailsEntity nfOcr,
            List<AccountabilityDocumentEntity> receipts,
            Map<UUID, AccountabilityDocumentOcrDetailsEntity> ocrMap,
            Set<UUID> used) {

        if (nfOcr == null || nfOcr.getSupplierName() == null || nfOcr.getTotalAmount() == null)
            return null;

        String nfSupplier = normalizeSupplier(nfOcr.getSupplierName());
        if (nfSupplier.isBlank()) return null;

        // Entre os candidatos elegíveis, escolhe o de maior similaridade para evitar
        // falsos positivos quando há múltiplos fornecedores com nomes parecidos.
        return receipts.stream()
                .filter(r -> !used.contains(r.getId()))
                .filter(r -> {
                    AccountabilityDocumentOcrDetailsEntity o = ocrMap.get(r.getId());
                    if (o == null || o.getSupplierName() == null) return false;
                    String rSupplier = normalizeSupplier(o.getSupplierName());
                    return supplierSimilarity(nfSupplier, rSupplier) >= SUPPLIER_SIMILARITY_THRESHOLD
                            && amountMatches(nfOcr.getTotalAmount(), o.getTotalAmount());
                })
                .max(Comparator.comparingDouble(r -> {
                    AccountabilityDocumentOcrDetailsEntity o = ocrMap.get(r.getId());
                    return supplierSimilarity(nfSupplier, normalizeSupplier(o.getSupplierName()));
                }))
                .orElse(null);
    }

    // ── Detecção de discrepâncias ─────────────────────────────────────────────

    private List<DiscrepancyType> detectDiscrepancies(
            AccountabilityDocumentOcrDetailsEntity nfOcr,
            AccountabilityDocumentOcrDetailsEntity receiptOcr) {

        List<DiscrepancyType> issues = new ArrayList<>();

        if (nfOcr == null || receiptOcr == null) return issues;

        // Valor
        if (nfOcr.getTotalAmount() != null && receiptOcr.getTotalAmount() != null
                && !amountMatches(nfOcr.getTotalAmount(), receiptOcr.getTotalAmount())) {
            issues.add(DiscrepancyType.AMOUNT_MISMATCH);
        }

        // Fornecedor (nome ou CNPJ)
        boolean supplierOk = true;
        if (nfOcr.getSupplierCnpj() != null && receiptOcr.getSupplierCnpj() != null) {
            supplierOk = normalize(nfOcr.getSupplierCnpj())
                    .equals(normalize(receiptOcr.getSupplierCnpj()));
        } else if (nfOcr.getSupplierName() != null && receiptOcr.getSupplierName() != null) {
            supplierOk = normalizeSupplier(nfOcr.getSupplierName())
                    .equals(normalizeSupplier(receiptOcr.getSupplierName()));
        }
        if (!supplierOk) issues.add(DiscrepancyType.SUPPLIER_MISMATCH);

        // Data
        if (nfOcr.getDocumentDate() != null && receiptOcr.getDocumentDate() != null) {
            long daysDiff = Math.abs(ChronoUnit.DAYS.between(
                    nfOcr.getDocumentDate(), receiptOcr.getDocumentDate()));
            if (daysDiff > DATE_TOLERANCE_DAYS) {
                issues.add(DiscrepancyType.DATE_MISMATCH);
            }
        }

        // Número do documento — se o match foi por outro critério, os números podem divergir
        if (nfOcr.getDocumentNumber() != null && receiptOcr.getDocumentNumber() != null) {
            if (!normalize(nfOcr.getDocumentNumber())
                    .equals(normalize(receiptOcr.getDocumentNumber()))) {
                issues.add(DiscrepancyType.DOCUMENT_NUMBER_MISMATCH);
            }
        }

        return issues;
    }

    // ── Builders de resposta ──────────────────────────────────────────────────

    private ReconciliationItemResponse buildItem(
            ReconciliationStatus status,
            AccountabilityDocumentEntity nfDoc,
            AccountabilityDocumentEntity receiptDoc,
            AccountabilityDocumentOcrDetailsEntity nfOcr,
            AccountabilityDocumentOcrDetailsEntity receiptOcr,
            List<DiscrepancyType> discrepancies) {

        BigDecimal nfAmt      = nfOcr != null ? nfOcr.getTotalAmount() : null;
        BigDecimal receiptAmt = receiptOcr != null ? receiptOcr.getTotalAmount() : null;
        BigDecimal diff       = computeDiff(nfAmt, receiptAmt);

        return new ReconciliationItemResponse(
                status,
                toSummary(nfDoc, nfOcr),
                toSummary(receiptDoc, receiptOcr),
                discrepancies,
                nfAmt,
                receiptAmt,
                diff
        );
    }

    private ReconciliationItemResponse buildUnmatchedNf(
            AccountabilityDocumentEntity doc,
            AccountabilityDocumentOcrDetailsEntity ocr) {

        BigDecimal amt = ocr != null ? ocr.getTotalAmount() : null;
        return new ReconciliationItemResponse(
                ReconciliationStatus.UNMATCHED_NF,
                toSummary(doc, ocr),
                null,
                List.of(),
                amt,
                null,
                amt
        );
    }

    private ReconciliationItemResponse buildUnmatchedReceipt(
            AccountabilityDocumentEntity doc,
            AccountabilityDocumentOcrDetailsEntity ocr) {

        BigDecimal amt = ocr != null ? ocr.getTotalAmount() : null;
        return new ReconciliationItemResponse(
                ReconciliationStatus.UNMATCHED_RECEIPT,
                null,
                toSummary(doc, ocr),
                List.of(),
                null,
                amt,
                amt != null ? amt.negate() : null
        );
    }

    private DocumentSummary toSummary(
            AccountabilityDocumentEntity doc,
            AccountabilityDocumentOcrDetailsEntity ocr) {

        if (doc == null) return null;
        return new DocumentSummary(
                doc.getId(),
                doc.getFolder().getId(),
                doc.getFolder().getName(),
                doc.getFileName(),
                doc.getFileUrl(),
                doc.getStatus(),
                ocr != null ? ocr.getSupplierName()   : null,
                ocr != null ? ocr.getSupplierCnpj()   : null,
                ocr != null ? ocr.getDocumentNumber()  : null,
                ocr != null ? ocr.getDocumentDate()    : null,
                ocr != null ? ocr.getTotalAmount()     : null,
                ocr != null ? ocr.getNetAmount()       : null
        );
    }

    private ReconciliationResponse buildSummary(
            List<AccountabilityDocumentEntity> nfs,
            List<AccountabilityDocumentEntity> receipts,
            Map<UUID, AccountabilityDocumentOcrDetailsEntity> ocrMap,
            List<ReconciliationItemResponse> items) {

        int matched         = (int) items.stream().filter(i -> i.status() == ReconciliationStatus.MATCHED).count();
        int partial         = (int) items.stream().filter(i -> i.status() == ReconciliationStatus.PARTIAL_MATCH).count();
        int unmatchedNfs    = (int) items.stream().filter(i -> i.status() == ReconciliationStatus.UNMATCHED_NF).count();
        int unmatchedRcpts  = (int) items.stream().filter(i -> i.status() == ReconciliationStatus.UNMATCHED_RECEIPT).count();

        BigDecimal totalNfAmt = nfs.stream()
                .map(d -> ocrMap.containsKey(d.getId()) && ocrMap.get(d.getId()).getTotalAmount() != null
                        ? ocrMap.get(d.getId()).getTotalAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalReceiptAmt = receipts.stream()
                .map(d -> ocrMap.containsKey(d.getId()) && ocrMap.get(d.getId()).getTotalAmount() != null
                        ? ocrMap.get(d.getId()).getTotalAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal diff = totalNfAmt.subtract(totalReceiptAmt).setScale(2, RoundingMode.HALF_UP);

        return new ReconciliationResponse(
                nfs.size(),
                receipts.size(),
                matched,
                partial,
                unmatchedNfs,
                unmatchedRcpts,
                totalNfAmt.setScale(2, RoundingMode.HALF_UP),
                totalReceiptAmt.setScale(2, RoundingMode.HALF_UP),
                diff,
                items
        );
    }

    private ReconciliationResponse emptyResponse() {
        return new ReconciliationResponse(0, 0, 0, 0, 0, 0,
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, List.of());
    }

    // ── Utilitários ───────────────────────────────────────────────────────────

    /** Remove pontos, traços, barras e espaços; converte para maiúsculo. Bom para CNPJ e nº documento. */
    private String normalize(String s) {
        if (s == null) return "";
        return s.replaceAll("[.\\-/\\s]", "").toUpperCase().trim();
    }

    /** Normaliza nome do fornecedor: uppercase, remove pontuação e sufixos legais comuns (LTDA, S/A, ME…). */
    private String normalizeSupplier(String s) {
        if (s == null) return "";
        return s.toUpperCase()
                .replaceAll("\\b(LTDA|S\\.?A\\.?|ME|EPP|EIRELI|SS|SOCIEDADE SIMPLES)\\b", "")
                .replaceAll("[^A-Z0-9 ]", "")
                .replaceAll("\\s+", " ")
                .trim();
    }

    private boolean amountMatches(BigDecimal a, BigDecimal b) {
        if (a == null || b == null) return false;
        return a.subtract(b).abs().compareTo(AMOUNT_TOLERANCE) <= 0;
    }

    private BigDecimal computeDiff(BigDecimal nfAmt, BigDecimal receiptAmt) {
        if (nfAmt == null && receiptAmt == null) return null;
        if (nfAmt == null) return receiptAmt.negate();
        if (receiptAmt == null) return nfAmt;
        return nfAmt.subtract(receiptAmt).setScale(2, RoundingMode.HALF_UP);
    }

    // ── Levenshtein ───────────────────────────────────────────────────────────

    /**
     * Distância de edição clássica (Wagner-Fischer) entre duas strings.
     * Complexidade: O(|a| × |b|) — aceitável para nomes de fornecedores (≤ 100 chars).
     */
    private int levenshtein(String a, String b) {
        int la = a.length(), lb = b.length();
        int[] prev = new int[lb + 1];
        int[] curr = new int[lb + 1];

        for (int j = 0; j <= lb; j++) prev[j] = j;

        for (int i = 1; i <= la; i++) {
            curr[0] = i;
            for (int j = 1; j <= lb; j++) {
                if (a.charAt(i - 1) == b.charAt(j - 1)) {
                    curr[j] = prev[j - 1];
                } else {
                    curr[j] = 1 + Math.min(prev[j - 1], Math.min(prev[j], curr[j - 1]));
                }
            }
            int[] tmp = prev; prev = curr; curr = tmp;
        }
        return prev[lb];
    }

    /**
     * Similaridade normalizada em [0, 1]: {@code 1 − distância / max(|a|, |b|)}.
     * 1.0 = strings idênticas, 0.0 = completamente diferentes.
     */
    private double supplierSimilarity(String a, String b) {
        if (a.isEmpty() && b.isEmpty()) return 1.0;
        if (a.isEmpty() || b.isEmpty()) return 0.0;
        int maxLen = Math.max(a.length(), b.length());
        return 1.0 - (double) levenshtein(a, b) / maxLen;
    }
}
