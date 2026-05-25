package com.domanitech.accountability.modules.accountabilities.reconciliation;

import com.domanitech.accountability.modules.accountabilities.details.entity.AccountabilityReportDetailsEntity;
import com.domanitech.accountability.modules.accountabilities.details.repository.AccountabilityReportDetailsRepository;
import com.domanitech.accountability.modules.accountabilities.documents.file.entity.AccountabilityDocumentEntity;
import com.domanitech.accountability.modules.accountabilities.documents.file.entity.AccountabilityDocumentOcrDetailsEntity;
import com.domanitech.accountability.modules.accountabilities.documents.file.enums.AccountabilityDocumentStatus;
import com.domanitech.accountability.modules.accountabilities.documents.file.enums.AccountabilityDocumentType;
import com.domanitech.accountability.modules.accountabilities.documents.file.repository.AccountabilityDocumentOcrRepository;
import com.domanitech.accountability.modules.accountabilities.documents.file.repository.AccountabilityDocumentRepository;
import com.domanitech.accountability.modules.accountabilities.documents.folder.repository.AccountabilityFolderRepository;
import com.domanitech.accountability.modules.accountabilities.reconciliation.response.DebugMatchResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Serviço centralizado de conciliação entre documentos OCR e linhas do relatório Excel.
 *
 * <p>Estratégia em 2 tiers:</p>
 * <ol>
 *   <li><b>Tier 1 — Número normalizado:</b> extrai apenas os dígitos de ambos os lados e
 *       remove zeros à esquerda antes de comparar. Isso resolve divergências de formato
 *       (ex: OCR extrai "001234", Excel armazena "1234" ou "NF-001234").</li>
 *   <li><b>Tier 2 — Valor + Data:</b> fallback quando o número não está disponível ou não
 *       corresponde. Compara o valor líquido do OCR com {@code netEmissionValue} do Excel,
 *       e a data do documento contra {@code emissionDate} (NOTA_FISCAL) ou
 *       {@code realizationDate} (RECEIPT).</li>
 * </ol>
 *
 * <p>O método {@link #rematchDocumentsForAccountability} é chamado após o Excel ser
 * persistido para corrigir a race condition onde o OCR de algum documento foi concluído
 * antes de o relatório estar disponível.</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentMatchingService {

    private final AccountabilityReportDetailsRepository reportDetailsRepository;
    private final AccountabilityDocumentRepository      documentRepository;
    private final AccountabilityFolderRepository        folderRepository;
    private final AccountabilityDocumentOcrRepository   ocrRepository;

    // ── API pública ──────────────────────────────────────────────────────────

    /**
     * Verifica se um documento OCR tem correspondência em alguma linha do relatório.
     *
     * @param accountabilityId ID da prestação de contas
     * @param type             tipo do documento (NOTA_FISCAL ou RECEIPT)
     * @param ocr              detalhes extraídos pelo OCR
     * @return o ID da linha do relatório correspondente, ou {@code Optional.empty()} se não houver match
     */
    public Optional<UUID> matchDocument(UUID accountabilityId,
                                        AccountabilityDocumentType type,
                                        AccountabilityDocumentOcrDetailsEntity ocr) {

        List<AccountabilityReportDetailsEntity> rows =
                reportDetailsRepository.findByAccountabilityId(accountabilityId);

        if (rows.isEmpty()) {
            log.debug("[Match] Nenhuma linha de relatório para accountability {}", accountabilityId);
            return Optional.empty();
        }

        UUID docId = ocr.getDocument() != null ? ocr.getDocument().getId() : null;

        // ── Tier 1: número do documento normalizado ──────────────────────────
        String normalizedOcr = normalizeDocumentNumber(ocr.getDocumentNumber());
        if (normalizedOcr != null) {
            Optional<AccountabilityReportDetailsEntity> hit = rows.stream()
                    .filter(r -> r.getDocumentNumber() != null)
                    .filter(r -> normalizedOcr.equals(normalizeDocumentNumber(r.getDocumentNumber())))
                    .findFirst();
            if (hit.isPresent()) {
                log.info("[Match Tier1] doc={} número='{}' → matched row={}", docId, normalizedOcr, hit.get().getId());
                return Optional.of(hit.get().getId());
            }
        }

        // ── Tier 2: valor + data ─────────────────────────────────────────────
        LocalDate date = ocr.getDocumentDate();
        if (date != null) {
            for (BigDecimal candidate : candidateAmounts(type, ocr)) {
                Optional<AccountabilityReportDetailsEntity> hit = rows.stream()
                        .filter(r -> r.getNetEmissionValue() != null)
                        .filter(r -> matchByAmountAndDate(r, type, candidate, date))
                        .findFirst();
                if (hit.isPresent()) {
                    log.info("[Match Tier2] doc={} valor={} data={} → matched row={}", docId, candidate, date, hit.get().getId());
                    return Optional.of(hit.get().getId());
                }
            }
        }

        return Optional.empty();
    }

    /**
     * Marca a linha do relatório como "Conciliado" se ainda não estiver nesse status.
     */
    @Transactional
    public void markReportLineReconciled(UUID reportLineId) {
        reportDetailsRepository.findById(reportLineId).ifPresent(line -> {
            if (!"Conciliado".equals(line.getReconciliationStatus())) {
                line.setReconciliationStatus("Conciliado");
                reportDetailsRepository.save(line);
            }
        });
    }

    /**
     * Reavalia {@code hasDocument} para todos os documentos com OCR concluído de uma
     * accountability. Deve ser chamado após o relatório Excel ser persistido.
     *
     * <p>Corrige a race condition onde o OCR foi processado antes do Excel estar disponível,
     * garantindo que documentos válidos não fiquem permanentemente marcados como
     * {@code hasDocument = false}.</p>
     */
    @Transactional
    public void rematchDocumentsForAccountability(UUID accountabilityId) {

        List<UUID> folderIds = folderRepository
                .findByAccountabilityId(accountabilityId)
                .stream()
                .map(f -> f.getId())
                .toList();

        if (folderIds.isEmpty()) {
            log.debug("[Rematch] Nenhuma pasta para accountability {}", accountabilityId);
            return;
        }

        List<AccountabilityDocumentEntity> docs = documentRepository.findByFolderIdIn(folderIds);

        // Carrega todos os OCRs em batch para evitar N+1
        List<UUID> docIds = docs.stream()
                .map(AccountabilityDocumentEntity::getId)
                .toList();

        Map<UUID, AccountabilityDocumentOcrDetailsEntity> ocrByDocId = ocrRepository
                .findByDocumentIdIn(docIds)
                .stream()
                .collect(Collectors.toMap(o -> o.getDocument().getId(), o -> o));

        int updated = 0;

        for (AccountabilityDocumentEntity doc : docs) {
            // Só processa documentos que já passaram pelo OCR
            if (doc.getStatus() != AccountabilityDocumentStatus.OCR_COMPLETED) continue;

            // BANK_STATEMENT e SUPPORTING_DOCUMENT não participam do matching
            if (doc.getDocumentType() == AccountabilityDocumentType.BANK_STATEMENT
                    || doc.getDocumentType() == AccountabilityDocumentType.SUPPORTING_DOCUMENT) continue;

            AccountabilityDocumentOcrDetailsEntity ocr = ocrByDocId.get(doc.getId());
            if (ocr == null) continue;

            Optional<UUID> matchedLineId = matchDocument(accountabilityId, doc.getDocumentType(), ocr);
            boolean newValue = matchedLineId.isPresent();

            if (newValue != doc.isHasDocument() || (newValue && doc.getMatchedReportLineId() == null)) {
                doc.setHasDocument(newValue);
                doc.setMatchedReportLineId(matchedLineId.orElse(null));
                documentRepository.save(doc);
                updated++;
                log.info("[Rematch] doc={} tipo={} hasDocument: {} → {} reportLine={}",
                        doc.getId(), doc.getDocumentType(), !newValue, newValue, doc.getMatchedReportLineId());
            }

            matchedLineId.ifPresent(this::markReportLineReconciled);
        }

        log.info("[Rematch] accountability={} — {}/{} documentos reavaliados, {} atualizados",
                accountabilityId, docs.size(), docs.size(), updated);
    }

    /**
     * Executa o re-match de todos os documentos e retorna resultado detalhado por documento.
     * Persiste as mudanças no banco, igual ao {@link #rematchDocumentsForAccountability}.
     */
    @Transactional
    public List<DebugMatchResult> debugRematch(UUID accountabilityId) {

        List<AccountabilityReportDetailsEntity> rows =
                reportDetailsRepository.findByAccountabilityId(accountabilityId);

        List<UUID> folderIds = folderRepository
                .findByAccountabilityId(accountabilityId)
                .stream().map(f -> f.getId()).toList();

        List<AccountabilityDocumentEntity> docs = folderIds.isEmpty()
                ? List.of()
                : documentRepository.findByFolderIdIn(folderIds);

        List<UUID> docIds = docs.stream().map(AccountabilityDocumentEntity::getId).toList();
        Map<UUID, AccountabilityDocumentOcrDetailsEntity> ocrByDocId = ocrRepository
                .findByDocumentIdIn(docIds).stream()
                .collect(Collectors.toMap(o -> o.getDocument().getId(), o -> o));

        List<DebugMatchResult> results = new ArrayList<>();

        for (AccountabilityDocumentEntity doc : docs) {

            boolean before = doc.isHasDocument();

            // ── BANK_STATEMENT / SUPPORTING_DOCUMENT — pulados ───────────────
            if (doc.getDocumentType() == AccountabilityDocumentType.BANK_STATEMENT
                    || doc.getDocumentType() == AccountabilityDocumentType.SUPPORTING_DOCUMENT) {
                results.add(new DebugMatchResult(
                        doc.getId(), doc.getFileName(), doc.getDocumentType(), doc.getStatus(),
                        null, null, null, null,
                        "SKIPPED", before, before, rows.size()));
                continue;
            }

            // ── Sem OCR ainda ─────────────────────────────────────────────────
            if (doc.getStatus() != AccountabilityDocumentStatus.OCR_COMPLETED) {
                results.add(new DebugMatchResult(
                        doc.getId(), doc.getFileName(), doc.getDocumentType(), doc.getStatus(),
                        null, null, null, null,
                        "NO_OCR", before, before, rows.size()));
                continue;
            }

            AccountabilityDocumentOcrDetailsEntity ocr = ocrByDocId.get(doc.getId());
            if (ocr == null) {
                results.add(new DebugMatchResult(
                        doc.getId(), doc.getFileName(), doc.getDocumentType(), doc.getStatus(),
                        null, null, null, null,
                        "NO_OCR", before, before, rows.size()));
                continue;
            }

            // ── Tier 1: número normalizado ────────────────────────────────────
            String rawNumber        = ocr.getDocumentNumber();
            String normalizedNumber = normalizeDocumentNumber(rawNumber);
            LocalDate date          = ocr.getDocumentDate();
            BigDecimal displayAmount = ocr.getNetAmount() != null ? ocr.getNetAmount() : ocr.getTotalAmount();

            String tier = "NO_MATCH";
            UUID matchedLineId = null;

            if (normalizedNumber != null) {
                Optional<AccountabilityReportDetailsEntity> hit = rows.stream()
                        .filter(r -> r.getDocumentNumber() != null)
                        .filter(r -> normalizedNumber.equals(normalizeDocumentNumber(r.getDocumentNumber())))
                        .findFirst();
                if (hit.isPresent()) {
                    tier = "TIER1_NUMBER";
                    matchedLineId = hit.get().getId();
                }
            }

            if ("NO_MATCH".equals(tier) && date != null) {
                outer:
                for (BigDecimal candidate : candidateAmounts(doc.getDocumentType(), ocr)) {
                    for (AccountabilityReportDetailsEntity r : rows) {
                        if (r.getNetEmissionValue() == null) continue;
                        if (matchByAmountAndDate(r, doc.getDocumentType(), candidate, date)) {
                            tier = "TIER2_AMOUNT_DATE";
                            matchedLineId = r.getId();
                            break outer;
                        }
                    }
                }
            }

            boolean matched = !"NO_MATCH".equals(tier);

            if (matched != before || (matched && doc.getMatchedReportLineId() == null)) {
                doc.setHasDocument(matched);
                doc.setMatchedReportLineId(matched ? matchedLineId : null);
                documentRepository.save(doc);
            }

            if (matchedLineId != null) markReportLineReconciled(matchedLineId);

            results.add(new DebugMatchResult(
                    doc.getId(), doc.getFileName(), doc.getDocumentType(), doc.getStatus(),
                    rawNumber, normalizedNumber, displayAmount, date,
                    tier, before, matched, rows.size()));
        }

        log.info("[DebugRematch] accountability={} — {} documentos avaliados, {} linhas no relatório",
                accountabilityId, docs.size(), rows.size());

        return results;
    }

    // ── helpers ──────────────────────────────────────────────────────────────

    /**
     * Normaliza um número de documento para comparação:
     * <ul>
     *   <li>"NF-001234"  → "1234"</li>
     *   <li>"001234"     → "1234"</li>
     *   <li>"2025/1234"  → "20251234" (todos os dígitos sem separador)</li>
     *   <li>"1234"       → "1234"</li>
     * </ul>
     */
    public static String normalizeDocumentNumber(String raw) {
        if (raw == null || raw.isBlank()) return null;
        String digits = raw.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) return null;
        String normalized = digits.replaceFirst("^0+", "");
        return normalized.isEmpty() ? "0" : normalized;
    }

    /**
     * Lista de valores candidatos para comparação no Tier 2, em ordem de prioridade.
     * <ul>
     *   <li>NOTA_FISCAL → tenta primeiro {@code netAmount}, depois {@code totalAmount}</li>
     *   <li>RECEIPT     → tenta apenas {@code totalAmount}</li>
     * </ul>
     * Incluir ambos evita falsos negativos quando o Excel usa o valor líquido mas o OCR
     * só extraiu o valor bruto (ou vice-versa).
     */
    private List<BigDecimal> candidateAmounts(AccountabilityDocumentType type,
                                              AccountabilityDocumentOcrDetailsEntity ocr) {
        List<BigDecimal> candidates = new ArrayList<>();
        if (type == AccountabilityDocumentType.NOTA_FISCAL) {
            if (ocr.getNetAmount() != null) candidates.add(ocr.getNetAmount());
        }
        if (ocr.getTotalAmount() != null) candidates.add(ocr.getTotalAmount());
        return candidates;
    }

    /**
     * Compara valor e data de uma linha do relatório contra os dados do OCR.
     *
     * <p>Para NOTA_FISCAL compara contra {@code emissionDate}.
     * Para RECEIPT compara contra {@code realizationDate} com fallback para {@code emissionDate}
     * (o comprovante de pagamento pode ter data igual à de emissão ou à de realização).</p>
     */
    private boolean matchByAmountAndDate(AccountabilityReportDetailsEntity row,
                                         AccountabilityDocumentType type,
                                         BigDecimal amount,
                                         LocalDate date) {
        if (row.getNetEmissionValue().compareTo(amount) != 0) return false;

        if (type == AccountabilityDocumentType.NOTA_FISCAL) {
            return date.equals(row.getEmissionDate());
        }

        // RECEIPT: aceita emissionDate OU realizationDate
        return date.equals(row.getRealizationDate()) || date.equals(row.getEmissionDate());
    }
}
