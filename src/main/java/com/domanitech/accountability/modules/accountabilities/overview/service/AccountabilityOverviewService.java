package com.domanitech.accountability.modules.accountabilities.overview.service;

import com.domanitech.accountability.modules.accountabilities.details.repository.AccountabilityReportDetailsRepository;
import com.domanitech.accountability.modules.accountabilities.documents.file.entity.AccountabilityDocumentEntity;
import com.domanitech.accountability.modules.accountabilities.documents.file.enums.AccountabilityDocumentStatus;
import com.domanitech.accountability.modules.accountabilities.documents.file.enums.AccountabilityDocumentType;
import com.domanitech.accountability.modules.accountabilities.documents.file.repository.AccountabilityDocumentRepository;
import com.domanitech.accountability.modules.accountabilities.documents.folder.repository.AccountabilityFolderRepository;
import com.domanitech.accountability.modules.accountabilities.overview.response.AccountabilityOverviewResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

/**
 * Serviço responsável por calcular e retornar a visão geral (overview) de uma accountability.
 * Agrega métricas de documentos, pastas, notas fiscais, comprovantes e linhas do relatório
 * para fornecer um resumo rápido do estado da prestação de contas.
 */
@Service
@RequiredArgsConstructor
public class AccountabilityOverviewService {

    private final AccountabilityFolderRepository folderRepository;
    private final AccountabilityDocumentRepository documentRepository;
    private final AccountabilityReportDetailsRepository reportDetailsRepository;

    /**
     * Calcula e retorna a visão geral de uma accountability com métricas agregadas de documentos,
     * status de OCR, notas fiscais validadas, comprovantes, pastas e linhas do relatório.
     *
     * @param accountabilityId identificador UUID da accountability
     * @return objeto com todos os totais e contagens calculados
     */
    public AccountabilityOverviewResponse getOverview(UUID accountabilityId) {

        // --- Folders --------------------------------------------------------
        List<UUID> folderIds = folderRepository
                .findByAccountabilityId(accountabilityId)
                .stream()
                .map(f -> f.getId())
                .toList();

        long totalFolders = folderIds.size();

        // --- Documents ------------------------------------------------------
        List<AccountabilityDocumentEntity> docs = folderIds.isEmpty()
                ? List.of()
                : documentRepository.findByFolderIdIn(folderIds);

        long totalDocuments   = docs.size();
        long docsUploaded     = count(docs, AccountabilityDocumentStatus.UPLOADED);
        long docsProcessing   = count(docs, AccountabilityDocumentStatus.PROCESSING);
        long docsOcrCompleted = count(docs, AccountabilityDocumentStatus.OCR_COMPLETED);
        long docsValidated    = count(docs, AccountabilityDocumentStatus.VALIDATED);
        long docsFailed       = count(docs, AccountabilityDocumentStatus.FAILED);
        long totalSizeBytes   = docs.stream()
                .mapToLong(d -> d.getFileSize() != null ? d.getFileSize() : 0L)
                .sum();

        // --- Nota fiscal matching -------------------------------------------
        long totalNotasFiscais = docs.stream()
                .filter(d -> d.getDocumentType() == AccountabilityDocumentType.NOTA_FISCAL)
                .count();

        long notasFiscaisValidadas = docs.stream()
                .filter(d -> d.getDocumentType() == AccountabilityDocumentType.NOTA_FISCAL
                          && d.isHasDocument())
                .count();

        // --- Comprovantes ---------------------------------------------------
        long totalComprovantes = docs.stream()
                .filter(d -> d.getDocumentType() == AccountabilityDocumentType.RECEIPT)
                .count();

        // --- Report lines ---------------------------------------------------
        long totalReportLines = reportDetailsRepository.countByAccountabilityId(accountabilityId);

        return new AccountabilityOverviewResponse(
                totalDocuments,
                docsUploaded,
                docsProcessing,
                docsOcrCompleted,
                docsValidated,
                docsFailed,
                totalSizeBytes,
                totalNotasFiscais,
                notasFiscaisValidadas,
                totalComprovantes,
                totalFolders,
                totalReportLines
        );
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private long count(List<AccountabilityDocumentEntity> docs, AccountabilityDocumentStatus status) {
        return docs.stream().filter(d -> d.getStatus() == status).count();
    }
}
