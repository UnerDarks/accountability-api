package com.domanitech.accountability.modules.accountabilities.details.service;

import com.domanitech.accountability.modules.accountabilities.details.entity.AccountabilityReportDetailsEntity;
import com.domanitech.accountability.modules.accountabilities.details.repository.AccountabilityReportDetailsRepository;
import com.domanitech.accountability.modules.accountabilities.details.response.AccountabilityReportDetailsResponse;
import com.domanitech.accountability.modules.accountabilities.details.response.AccountabilityReportDetailsResponse.LinkedDocumentSummary;
import com.domanitech.accountability.modules.accountabilities.documents.file.entity.AccountabilityDocumentEntity;
import com.domanitech.accountability.modules.accountabilities.documents.file.entity.AccountabilityDocumentOcrDetailsEntity;
import com.domanitech.accountability.modules.accountabilities.documents.file.repository.AccountabilityDocumentOcrRepository;
import com.domanitech.accountability.modules.accountabilities.documents.file.repository.AccountabilityDocumentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Serviço responsável por retornar as linhas detalhadas do relatório Excel de uma accountability,
 * enriquecendo cada linha com os documentos digitalizados e os dados de OCR vinculados.
 */
@Service
@RequiredArgsConstructor
public class AccountabilityReportDetailsService {

    private final AccountabilityReportDetailsRepository repository;
    private final AccountabilityDocumentRepository documentRepository;
    private final AccountabilityDocumentOcrRepository ocrRepository;

    /**
     * Busca as linhas do relatório de uma accountability e enriquece cada linha com os
     * documentos vinculados e os dados extraídos via OCR, realizando o carregamento
     * em batch para evitar o problema de N+1 consultas.
     *
     * @param accountabilityId identificador UUID da accountability
     * @return lista de linhas do relatório com documentos e dados de OCR associados;
     *         retorna lista vazia se não houver linhas cadastradas
     */
    public List<AccountabilityReportDetailsResponse> findByAccountabilityId(UUID accountabilityId) {
        List<AccountabilityReportDetailsEntity> lines = repository.findByAccountabilityId(accountabilityId);

        if (lines.isEmpty()) return List.of();

        List<UUID> lineIds = lines.stream().map(AccountabilityReportDetailsEntity::getId).toList();

        // Batch: all documents linked to these report lines
        List<AccountabilityDocumentEntity> linkedDocs = documentRepository.findByMatchedReportLineIdIn(lineIds);

        List<UUID> docIds = linkedDocs.stream().map(AccountabilityDocumentEntity::getId).toList();
        Map<UUID, AccountabilityDocumentOcrDetailsEntity> ocrByDocId = docIds.isEmpty()
                ? Map.of()
                : ocrRepository.findByDocumentIdIn(docIds).stream()
                        .collect(Collectors.toMap(o -> o.getDocument().getId(), o -> o));

        // Group documents by the report line they belong to
        Map<UUID, List<AccountabilityDocumentEntity>> docsByLineId = linkedDocs.stream()
                .collect(Collectors.groupingBy(AccountabilityDocumentEntity::getMatchedReportLineId));

        return lines.stream()
                .map(line -> {
                    List<LinkedDocumentSummary> summaries = docsByLineId
                            .getOrDefault(line.getId(), List.of())
                            .stream()
                            .map(doc -> toSummary(doc, ocrByDocId.get(doc.getId())))
                            .toList();
                    return toResponse(line, summaries);
                })
                .toList();
    }

    private AccountabilityReportDetailsResponse toResponse(AccountabilityReportDetailsEntity e,
                                                           List<LinkedDocumentSummary> linkedDocuments) {
        return new AccountabilityReportDetailsResponse(
                e.getId(),
                e.getExcelStatus(),
                e.getSupplierName(),
                e.getDocumentNumber(),
                e.getEmissionDate()    != null ? e.getEmissionDate().toString()    : null,
                e.getRealizationDate() != null ? e.getRealizationDate().toString() : null,
                e.getNetEmissionValue(),
                e.getReconciliationStatus(),
                linkedDocuments
        );
    }

    private LinkedDocumentSummary toSummary(AccountabilityDocumentEntity doc,
                                            AccountabilityDocumentOcrDetailsEntity ocr) {
        BigDecimal amount = ocr != null
                ? (ocr.getNetAmount() != null ? ocr.getNetAmount() : ocr.getTotalAmount())
                : null;
        String supplierName = ocr != null ? ocr.getSupplierName() : null;
        String documentNumber = ocr != null ? ocr.getDocumentNumber() : null;
        return new LinkedDocumentSummary(
                doc.getId(),
                doc.getFileName(),
                doc.getDocumentType().name(),
                supplierName,
                documentNumber,
                amount
        );
    }
}
