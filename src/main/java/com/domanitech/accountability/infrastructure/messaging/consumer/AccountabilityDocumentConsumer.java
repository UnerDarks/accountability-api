package com.domanitech.accountability.infrastructure.messaging.consumer;

import com.domanitech.accountability.infrastructure.messaging.config.AttachmentsProcessorsConfig;
import com.domanitech.accountability.infrastructure.messaging.config.RabbitMQConfig;
import com.domanitech.accountability.infrastructure.messaging.event.AccountabilityDocumentUploadedEvent;
import com.domanitech.accountability.infrastructure.storage.service.StorageService;
import com.domanitech.accountability.infrastructure.worker.service.GoogleDocumentIAService;
import com.domanitech.accountability.modules.accountabilities.reconciliation.DocumentMatchingService;
import com.domanitech.accountability.modules.accountabilities.documents.file.entity.AccountabilityDocumentEntity;
import com.domanitech.accountability.modules.accountabilities.documents.file.entity.AccountabilityDocumentOcrDetailsEntity;
import com.domanitech.accountability.modules.accountabilities.documents.file.enums.AccountabilityDocumentStatus;
import com.domanitech.accountability.modules.accountabilities.documents.file.repository.AccountabilityDocumentOcrRepository;
import com.domanitech.accountability.modules.accountabilities.documents.file.repository.AccountabilityDocumentRepository;
import com.domanitech.accountability.modules.ocr.data.InvoiceExtractionResult;
import com.domanitech.accountability.modules.ocr.data.ReceiptExtractionResult;
import com.domanitech.accountability.modules.ocr.service.DocumentParserService;
import com.domanitech.accountability.shared.exception.http.NotFoundException;
import com.google.cloud.documentai.v1beta3.Document;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

/**
 * Consumidor RabbitMQ responsável por processar documentos de accountability via OCR.
 * Escuta a fila de documentos, faz download do arquivo do GCS, processa com o
 * Google Document AI, persiste os dados extraídos e aciona o re-matching de documentos.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AccountabilityDocumentConsumer {

    private final AccountabilityDocumentRepository documentRepository;
    private final AccountabilityDocumentOcrRepository ocrRepository;
    private final StorageService storageService;
    private final GoogleDocumentIAService documentIAService;
    private final AttachmentsProcessorsConfig processorsConfig;
    private final DocumentParserService documentParserService;
    private final DocumentMatchingService documentMatchingService;

    @Value("${google.cloud.projectId}")
    private String projectId;

    @Value("${google.cloud.document-ai.location}")
    private String location;

    @Transactional
    @RabbitListener(queues = RabbitMQConfig.DOCUMENT_OCR_QUEUE)
    public void process(AccountabilityDocumentUploadedEvent event) {
        try {
            AccountabilityDocumentEntity document = documentRepository.findById(event.documentId())
                    .orElseThrow(() -> new NotFoundException("Document not found: " + event.documentId()));

            document.setStatus(AccountabilityDocumentStatus.PROCESSING);
            documentRepository.save(document);

            byte[] file = storageService.download(event.filePath());

            switch (event.documentType()) {
                case NOTA_FISCAL, RECEIPT -> processOcr(event, document, file);
                case BANK_STATEMENT -> {
                    log.info("BANK_STATEMENT — documento {} marcado como validado sem OCR", event.documentId());
                    document.setStatus(AccountabilityDocumentStatus.VALIDATED);
                    documentRepository.save(document);
                }
                case SUPPORTING_DOCUMENT -> {
                    log.info("SUPPORTING_DOCUMENT — documento {} validado automaticamente (sem OCR/matching)", event.documentId());
                    document.setStatus(AccountabilityDocumentStatus.VALIDATED);
                    documentRepository.save(document);
                }
            }

        } catch (Exception ex) {
            log.error("Falha ao processar documento {}: {}", event.documentId(), ex.getMessage(), ex);

            documentRepository.findById(event.documentId()).ifPresent(doc -> {
                doc.setStatus(AccountabilityDocumentStatus.FAILED);
                documentRepository.save(doc);
            });

            throw new AmqpRejectAndDontRequeueException(ex);
        }
    }

    // ── OCR processing ────────────────────────────────────────────────────────

    private void processOcr(AccountabilityDocumentUploadedEvent event,
                             AccountabilityDocumentEntity document,
                             byte[] file) {

        String processorId = switch (event.documentType()) {
            case NOTA_FISCAL -> processorsConfig.getInvoice();
            case RECEIPT     -> processorsConfig.getReceipt();
            default          -> throw new IllegalArgumentException(
                    "Unsupported type for OCR: " + event.documentType());
        };

        Document parsed = documentIAService.processDocument(
                projectId, location, processorId, file, event.contentType()
        );

        // ── Extrai campos via OCR ────────────────────────────────────────────
        AccountabilityDocumentOcrDetailsEntity ocrDetails = switch (event.documentType()) {
            case NOTA_FISCAL -> {
                InvoiceExtractionResult r = documentParserService.parserInvoice(parsed);
                yield AccountabilityDocumentOcrDetailsEntity.builder()
                        .document(document)
                        .supplierName(r.supplierName())
                        .supplierCnpj(r.supplierCnpj())
                        .documentNumber(r.invoiceId())
                        .documentDate(r.invoiceDate())
                        .totalAmount(r.totalAmount())
                        .netAmount(r.netAmount())
                        .build();
            }
            case RECEIPT -> {
                ReceiptExtractionResult r = documentParserService.parserReceipt(parsed);
                yield AccountabilityDocumentOcrDetailsEntity.builder()
                        .document(document)
                        .supplierName(r.supplierName())
                        .supplierCnpj(r.supplierCnpj())
                        .documentNumber(r.documentNumber())
                        .documentDate(r.receiptDate())
                        .totalAmount(r.totalAmount())
                        .build();
            }
            default -> throw new IllegalArgumentException("Unexpected type: " + event.documentType());
        };

        // Persiste OCR antes do matching para garantir que o ID está disponível
        AccountabilityDocumentOcrDetailsEntity savedOcr = ocrRepository.save(ocrDetails);

        // ── Matching contra o relatório (NOTA_FISCAL e RECEIPT participam) ───
        UUID accountabilityId = document.getFolder().getAccountability().getId();
        Optional<UUID> matchedLineId = documentMatchingService.matchDocument(
                accountabilityId, event.documentType(), savedOcr);

        document.setHasDocument(matchedLineId.isPresent());
        document.setMatchedReportLineId(matchedLineId.orElse(null));
        document.setStatus(AccountabilityDocumentStatus.OCR_COMPLETED);
        documentRepository.save(document);

        matchedLineId.ifPresent(documentMatchingService::markReportLineReconciled);

        log.info("OCR concluído — doc={} tipo={} hasDocument={} reportLine={}",
                document.getId(), event.documentType(), matchedLineId.isPresent(), matchedLineId.orElse(null));
    }
}
