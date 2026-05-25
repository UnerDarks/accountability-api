package com.domanitech.accountability.modules.accountabilities.riskscore.service;

import com.domanitech.accountability.modules.accountabilities.details.entity.AccountabilityReportDetailsEntity;
import com.domanitech.accountability.modules.accountabilities.details.repository.AccountabilityReportDetailsRepository;
import com.domanitech.accountability.modules.accountabilities.documents.file.entity.AccountabilityDocumentEntity;
import com.domanitech.accountability.modules.accountabilities.documents.file.entity.AccountabilityDocumentOcrDetailsEntity;
import com.domanitech.accountability.modules.accountabilities.documents.file.entity.DocumentFlagEntity;
import com.domanitech.accountability.modules.accountabilities.documents.file.enums.AccountabilityDocumentStatus;
import com.domanitech.accountability.modules.accountabilities.documents.file.enums.AccountabilityDocumentType;
import com.domanitech.accountability.modules.accountabilities.documents.file.repository.AccountabilityDocumentOcrRepository;
import com.domanitech.accountability.modules.accountabilities.documents.file.repository.AccountabilityDocumentRepository;
import com.domanitech.accountability.modules.accountabilities.documents.file.repository.DocumentFlagRepository;
import com.domanitech.accountability.modules.accountabilities.documents.folder.repository.AccountabilityFolderRepository;
import com.domanitech.accountability.modules.accountabilities.reconciliation.enums.ReconciliationStatus;
import com.domanitech.accountability.modules.accountabilities.reconciliation.response.ReconciliationResponse;
import com.domanitech.accountability.modules.accountabilities.reconciliation.service.ReconciliationService;
import com.domanitech.accountability.modules.accountabilities.riskscore.enums.RiskLevel;
import com.domanitech.accountability.modules.accountabilities.riskscore.response.RiskScoreResponse;
import com.domanitech.accountability.modules.accountabilities.riskscore.response.RiskScoreResponse.RiskScoreBreakdown;
import com.domanitech.accountability.modules.accountabilities.riskscore.response.RiskScoreResponse.ScoreComponent;
import com.domanitech.accountability.modules.accountabilities.documents.file.enums.DocumentFlagServerty;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Calcula o score de risco (0–100) de uma prestação de contas.
 *
 * <h3>Componentes e pesos:</h3>
 * <ul>
 *   <li>Cobertura OCR             → até 25 pts</li>
 *   <li>Severidade de Flags       → até 25 pts</li>
 *   <li>Divergência Financeira    → até 25 pts</li>
 *   <li>Cobertura Documental      → até 15 pts</li>
 *   <li>Vínculo NF ↔ Comprovante  → até 10 pts</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
public class RiskScoreService {

    private static final int MAX_OCR_COVERAGE  = 25;
    private static final int MAX_FLAG_SEVERITY = 25;
    private static final int MAX_FINANCIAL_DIV = 25;
    private static final int MAX_DOC_COVERAGE  = 15;
    private static final int MAX_NF_RECEIPT    = 10;

    private final AccountabilityDocumentRepository   documentRepository;
    private final AccountabilityDocumentOcrRepository ocrRepository;
    private final DocumentFlagRepository             flagRepository;
    private final AccountabilityReportDetailsRepository reportRepository;
    private final AccountabilityFolderRepository     folderRepository;
    private final ReconciliationService              reconciliationService;

    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Calcula o score de risco de uma accountability somando os cinco componentes ponderados.
     * O resultado é cacheado para evitar reprocessamento enquanto os dados não mudam.
     *
     * @param accountabilityId identificador UUID da accountability
     * @return objeto com score total (0–100), nível de risco e breakdown por componente;
     *         retorna score zero se não houver pastas ou documentos cadastrados
     */
    @Cacheable(value = "riskScore", key = "#accountabilityId")
    @Transactional(readOnly = true)
    public RiskScoreResponse calculate(UUID accountabilityId) {

        // 1. Carrega folders + documentos
        List<UUID> folderIds = folderRepository.findByAccountabilityId(accountabilityId)
                .stream().map(f -> f.getId()).toList();

        if (folderIds.isEmpty()) return zeroScore();

        List<AccountabilityDocumentEntity> allDocs =
                documentRepository.findByFolderIdIn(folderIds);

        if (allDocs.isEmpty()) return zeroScore();

        List<UUID> docIds = allDocs.stream().map(AccountabilityDocumentEntity::getId).toList();

        // 2. Carrega OCR em batch
        Map<UUID, AccountabilityDocumentOcrDetailsEntity> ocrMap =
                ocrRepository.findByDocumentIdIn(docIds).stream()
                        .collect(Collectors.toMap(o -> o.getDocument().getId(), o -> o));

        // 3. Carrega flags abertas em batch
        List<DocumentFlagEntity> openFlags =
                flagRepository.findByDocumentIdInAndResolvedAtIsNull(docIds);

        // 4. Carrega linhas do relatório
        List<AccountabilityReportDetailsEntity> reportLines =
                reportRepository.findByAccountabilityId(accountabilityId);

        // 5. Conciliação NF ↔ Comprovante (reutiliza serviço existente)
        ReconciliationResponse reconciliation =
                reconciliationService.reconcile(accountabilityId);

        // 6. Calcula cada componente
        ScoreComponent ocrComp  = calcOcrCoverage(allDocs);
        ScoreComponent flagComp = calcFlagSeverity(openFlags);
        ScoreComponent finComp  = calcFinancialDivergence(allDocs, ocrMap, reportLines);
        ScoreComponent docComp  = calcDocCoverage(ocrMap, reportLines);
        ScoreComponent nfComp   = calcNfReceiptMatch(reconciliation);

        int total = clamp(ocrComp.score() + flagComp.score()
                + finComp.score() + docComp.score() + nfComp.score());

        return new RiskScoreResponse(
                total,
                RiskLevel.fromScore(total),
                new RiskScoreBreakdown(ocrComp, flagComp, finComp, docComp, nfComp)
        );
    }

    // ── Componente 1: Cobertura OCR (25 pts) ─────────────────────────────────

    private ScoreComponent calcOcrCoverage(List<AccountabilityDocumentEntity> docs) {
        long total  = docs.size();
        long failed = docs.stream()
                .filter(d -> d.getStatus() == AccountabilityDocumentStatus.FAILED)
                .count();
        long processed = docs.stream()
                .filter(d -> d.getStatus() == AccountabilityDocumentStatus.OCR_COMPLETED
                          || d.getStatus() == AccountabilityDocumentStatus.VALIDATED)
                .count();

        if (total == 0) return new ScoreComponent("Cobertura OCR", MAX_OCR_COVERAGE, MAX_OCR_COVERAGE, "Sem documentos para avaliar");

        double coveragePct = (double) processed / total * 100.0;
        int pts;
        String detail;

        if (failed == 0 && coveragePct >= 100.0) {
            pts    = MAX_OCR_COVERAGE;
            detail = "100% dos documentos processados com sucesso";
        } else if (failed == 0) {
            pts    = (int) Math.round(MAX_OCR_COVERAGE * (coveragePct / 100.0));
            detail = String.format("%.0f%% dos documentos processados (%d aguardando)", coveragePct, total - processed);
        } else {
            pts    = (int) Math.max(0, Math.round(MAX_OCR_COVERAGE * (1.0 - (double) failed / total)));
            detail = String.format("%d documento%s com falha no OCR (%.0f%% cobertura)",
                    failed, failed > 1 ? "s" : "", coveragePct);
        }

        return new ScoreComponent("Cobertura OCR", pts, MAX_OCR_COVERAGE, detail);
    }

    // ── Componente 2: Severidade de Flags (25 pts) ───────────────────────────

    private ScoreComponent calcFlagSeverity(List<DocumentFlagEntity> openFlags) {
        if (openFlags.isEmpty()) {
            return new ScoreComponent("Flags Abertas", MAX_FLAG_SEVERITY, MAX_FLAG_SEVERITY,
                    "Nenhuma flag pendente de resolução");
        }

        int penalty = 0;
        for (DocumentFlagEntity flag : openFlags) {
            penalty += switch (flag.getServerty()) {
                case URGENT -> 10;
                case HIGH   -> 6;
                case MEDIUM -> 3;
                case LOW    -> 1;
            };
        }

        long urgent = openFlags.stream().filter(f -> f.getServerty() == DocumentFlagServerty.URGENT).count();
        long high   = openFlags.stream().filter(f -> f.getServerty() == DocumentFlagServerty.HIGH).count();

        int pts    = clamp(MAX_FLAG_SEVERITY - penalty, 0, MAX_FLAG_SEVERITY);
        String detail = buildFlagDetail(openFlags.size(), urgent, high);

        return new ScoreComponent("Flags Abertas", pts, MAX_FLAG_SEVERITY, detail);
    }

    private String buildFlagDetail(int total, long urgent, long high) {
        if (urgent > 0) return String.format("%d flag%s urgente%s entre %d abertas",
                urgent, urgent > 1 ? "s" : "", urgent > 1 ? "s" : "", total);
        if (high > 0)   return String.format("%d flag%s de alta severidade entre %d abertas",
                high, high > 1 ? "s" : "", total);
        return String.format("%d flag%s abertas — todas de baixa a média severidade",
                total, total > 1 ? "s" : "");
    }

    // ── Componente 3: Divergência Financeira (25 pts) ────────────────────────

    private ScoreComponent calcFinancialDivergence(
            List<AccountabilityDocumentEntity> docs,
            Map<UUID, AccountabilityDocumentOcrDetailsEntity> ocrMap,
            List<AccountabilityReportDetailsEntity> reportLines) {

        BigDecimal reportTotal = reportLines.stream()
                .map(r -> r.getNetEmissionValue() != null ? r.getNetEmissionValue() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal ocrTotal = docs.stream()
                .map(d -> {
                    AccountabilityDocumentOcrDetailsEntity ocr = ocrMap.get(d.getId());
                    return ocr != null && ocr.getNetAmount() != null ? ocr.getNetAmount() : BigDecimal.ZERO;
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (reportTotal.compareTo(BigDecimal.ZERO) == 0) {
            return new ScoreComponent("Divergência Financeira", MAX_FINANCIAL_DIV, MAX_FINANCIAL_DIV,
                    "Relatório sem valor declarado — sem base para comparação");
        }

        BigDecimal diff    = ocrTotal.subtract(reportTotal).abs();
        double    diffPct  = diff.doubleValue() / reportTotal.doubleValue();

        int pts;
        String detail;

        if (diffPct < 0.001) {
            pts    = MAX_FINANCIAL_DIV;
            detail = String.format("Valores conferem: relatório R$%.2f · OCR R$%.2f",
                    reportTotal.doubleValue(), ocrTotal.doubleValue());
        } else if (diffPct < 0.05) {
            pts    = (int) Math.round(MAX_FINANCIAL_DIV * (1.0 - diffPct / 0.05) * 0.7 + MAX_FINANCIAL_DIV * 0.3);
            detail = String.format("Divergência de %.1f%% (R$%.2f) — dentro da margem aceitável",
                    diffPct * 100, diff.doubleValue());
        } else if (diffPct < 0.15) {
            pts    = (int) Math.round(MAX_FINANCIAL_DIV * 0.3 * (1.0 - (diffPct - 0.05) / 0.10));
            detail = String.format("Divergência de %.1f%% (R$%.2f) — acima da margem aceitável",
                    diffPct * 100, diff.doubleValue());
        } else {
            pts    = 0;
            detail = String.format("Divergência crítica de %.1f%% (R$%.2f) entre relatório e OCR",
                    diffPct * 100, diff.doubleValue());
        }

        return new ScoreComponent("Divergência Financeira", clamp(pts, 0, MAX_FINANCIAL_DIV), MAX_FINANCIAL_DIV, detail);
    }

    // ── Componente 4: Cobertura Documental (15 pts) ──────────────────────────

    /**
     * Verifica que percentual das linhas do relatório (que têm número de documento)
     * possui um arquivo digitalizado correspondente via OCR.
     */
    private ScoreComponent calcDocCoverage(
            Map<UUID, AccountabilityDocumentOcrDetailsEntity> ocrMap,
            List<AccountabilityReportDetailsEntity> reportLines) {

        List<AccountabilityReportDetailsEntity> linesWithNumber = reportLines.stream()
                .filter(r -> r.getDocumentNumber() != null && !r.getDocumentNumber().isBlank())
                .toList();

        if (linesWithNumber.isEmpty()) {
            return new ScoreComponent("Cobertura Documental", MAX_DOC_COVERAGE, MAX_DOC_COVERAGE,
                    "Relatório sem números de documento — não aplicável");
        }

        Set<String> ocrDocNumbers = ocrMap.values().stream()
                .filter(ocr -> ocr.getDocumentNumber() != null)
                .map(ocr -> ocr.getDocumentNumber().trim().toUpperCase())
                .collect(Collectors.toSet());

        long matched = linesWithNumber.stream()
                .filter(r -> ocrDocNumbers.contains(r.getDocumentNumber().trim().toUpperCase()))
                .count();

        double coveragePct = (double) matched / linesWithNumber.size() * 100.0;
        int pts = (int) Math.round(MAX_DOC_COVERAGE * (coveragePct / 100.0));

        String detail = coveragePct >= 100.0
                ? String.format("Todos os %d documentos do relatório localizados no sistema", linesWithNumber.size())
                : String.format("%.0f%% de cobertura — %d/%d documentos encontrados",
                        coveragePct, matched, linesWithNumber.size());

        return new ScoreComponent("Cobertura Documental", clamp(pts, 0, MAX_DOC_COVERAGE), MAX_DOC_COVERAGE, detail);
    }

    // ── Componente 5: Vínculo NF ↔ Comprovante (10 pts) ─────────────────────

    private ScoreComponent calcNfReceiptMatch(ReconciliationResponse reconciliation) {
        int totalNfs = reconciliation.totalNfs();

        if (totalNfs == 0) {
            return new ScoreComponent("Vínculo NF ↔ Comprovante", MAX_NF_RECEIPT, MAX_NF_RECEIPT,
                    "Sem notas fiscais para conciliar");
        }

        long vinculadas = reconciliation.items().stream()
                .filter(i -> i.status() == ReconciliationStatus.MATCHED
                          || i.status() == ReconciliationStatus.PARTIAL_MATCH)
                .count();

        double pct = (double) vinculadas / totalNfs * 100.0;
        int pts    = (int) Math.round(MAX_NF_RECEIPT * (pct / 100.0));

        int partial      = reconciliation.partialMatches();
        int unmatchedNfs = reconciliation.unmatchedNfs();

        String detail;
        if (unmatchedNfs == 0 && partial == 0) {
            detail = String.format("Todas as %d NFs vinculadas a comprovantes com sucesso", totalNfs);
        } else if (unmatchedNfs > 0) {
            detail = String.format("%.0f%% vinculadas — %d NF%s sem comprovante correspondente",
                    pct, unmatchedNfs, unmatchedNfs > 1 ? "s" : "");
        } else {
            detail = String.format("%.0f%% vinculadas — %d par%s com divergências detectadas",
                    pct, partial, partial > 1 ? "es" : "");
        }

        return new ScoreComponent("Vínculo NF ↔ Comprovante", clamp(pts, 0, MAX_NF_RECEIPT), MAX_NF_RECEIPT, detail);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private int clamp(int value) {
        return Math.max(0, Math.min(100, value));
    }

    private int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private RiskScoreResponse zeroScore() {
        ScoreComponent zero = new ScoreComponent("—", 0, 0, "Sem dados suficientes");
        return new RiskScoreResponse(0, RiskLevel.CRITICAL,
                new RiskScoreBreakdown(zero, zero, zero, zero, zero));
    }
}
