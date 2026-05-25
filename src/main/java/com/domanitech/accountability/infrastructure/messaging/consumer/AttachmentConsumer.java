package com.domanitech.accountability.infrastructure.messaging.consumer;

import com.domanitech.accountability.infrastructure.messaging.config.AttachmentsProcessorsConfig;
import com.domanitech.accountability.infrastructure.messaging.config.RabbitMQConfig;
import com.domanitech.accountability.infrastructure.messaging.event.AttachmentUploadedEvent;
import com.domanitech.accountability.infrastructure.storage.service.StorageService;
import com.domanitech.accountability.infrastructure.worker.data.ExcelReportRow;
import com.domanitech.accountability.infrastructure.worker.service.ExcelProcessingService;
import com.domanitech.accountability.infrastructure.worker.service.GoogleDocumentIAService;
import com.domanitech.accountability.modules.accountabilities.details.entity.AccountabilityReportDetailsEntity;
import com.domanitech.accountability.modules.accountabilities.details.repository.AccountabilityReportDetailsRepository;
import com.domanitech.accountability.modules.accountabilities.core.entity.AccountabilityEntity;
import com.domanitech.accountability.modules.category.entity.CategoryEntity;
import com.domanitech.accountability.modules.category.repository.CategoryRepository;
import com.domanitech.accountability.modules.expense.attachments.entity.AttachmentEntity;
import com.domanitech.accountability.modules.expense.attachments.enums.AttachmentStatus;
import com.domanitech.accountability.modules.expense.attachments.repository.AttachmentRepository;
import com.domanitech.accountability.modules.expense.item.repository.ExpenseRepository;
import com.domanitech.accountability.modules.expense.itemdetails.entity.InvoiceDetailsEntity;
import com.domanitech.accountability.modules.expense.itemdetails.entity.ReceiptDetailsEntity;
import com.domanitech.accountability.modules.expense.itemdetails.repository.InvoiceDetailsRepository;
import com.domanitech.accountability.modules.expense.itemdetails.repository.ReceiptDetailsRepository;
import com.domanitech.accountability.modules.accountabilities.reconciliation.DocumentMatchingService;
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

import java.util.List;

/**
 * Consumidor RabbitMQ responsável por processar anexos de despesas via OCR.
 * Escuta a fila de anexos, faz download do arquivo do GCS, envia ao Google Document AI,
 * persiste os dados extraídos (NFS-e ou comprovante) e aciona o re-matching de documentos.
 * Em caso de falha, rejeita a mensagem sem re-enfileirar para evitar loops de erro.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AttachmentConsumer {

    private final GoogleDocumentIAService documentIAService;
    private final AttachmentsProcessorsConfig processorsConfig;
    private final DocumentParserService documentParserService;
    private final InvoiceDetailsRepository invoiceDetailsRepository;
    private final ReceiptDetailsRepository receiptDetailsRepository;
    private final AttachmentRepository attachmentRepository;
    private final StorageService storageService;

    // Excel processing
    private final ExcelProcessingService excelProcessingService;
    private final ExpenseRepository expenseRepository;
    private final CategoryRepository categoryRepository;
    private final AccountabilityReportDetailsRepository reportDetailRepository;

    // Re-matching após Excel persistido
    private final DocumentMatchingService documentMatchingService;

    @Value("${google.cloud.projectId}")
    private String projectId;

    @Value("${google.cloud.document-ai.location}")
    private String location;

    @Transactional
    @RabbitListener(queues = RabbitMQConfig.OCR_QUEUE)
    public void process(AttachmentUploadedEvent event) {
        try {
            AttachmentEntity attachment = attachmentRepository.findById(event.attachmentId())
                    .orElseThrow(() -> new NotFoundException("Attachment not found."));

            byte[] file = storageService.download(event.filePath());

            switch (event.type()) {
                case RECEIPT, INVOICE -> processOcrDocument(event, attachment, file);
                case EXCEL_REPORT     -> processExcelReport(attachment, file);
                case BANK_STATEMENT   -> {
                    log.info("BANK_STATEMENT — attachment {} marcado como validado", event.attachmentId());
                    attachment.setStatus(AttachmentStatus.VALIDATED);
                    attachmentRepository.save(attachment);
                }
            }

        } catch (Exception ex) {
            log.error("Falha ao processar attachment {}: {}", event.filePath(), ex.getMessage());
            attachmentRepository.findById(event.attachmentId()).ifPresent(att -> {
                att.setStatus(AttachmentStatus.OCR_FAILED);
                attachmentRepository.save(att);
            });
            throw new AmqpRejectAndDontRequeueException(ex);
        }
    }

    // ── OCR: RECEIPT / INVOICE ────────────────────────────────────────────────

    private void processOcrDocument(AttachmentUploadedEvent event,
                                     AttachmentEntity attachment,
                                     byte[] file) {
        String processorId = switch (event.type()) {
            case RECEIPT -> processorsConfig.getReceipt();
            case INVOICE -> processorsConfig.getInvoice();
            default      -> throw new IllegalArgumentException("Unsupported type for OCR: " + event.type());
        };

        Document document = documentIAService.processDocument(
                projectId, location, processorId, file, attachment.getContentType()
        );

        switch (event.type()) {
            case INVOICE -> {
                InvoiceExtractionResult result = documentParserService.parserInvoice(document);
                invoiceDetailsRepository.save(InvoiceDetailsEntity.builder()
                        .attachment(attachment)
                        .supplierName(result.supplierName())
                        .supplierCnpj(result.supplierCnpj())
                        .invoiceNumber(result.invoiceId())
                        .invoiceDate(result.invoiceDate())
                        .totalAmount(result.totalAmount())
                        .netAmount(result.netAmount())
                        .build());
            }
            case RECEIPT -> {
                ReceiptExtractionResult result = documentParserService.parserReceipt(document);
                receiptDetailsRepository.save(ReceiptDetailsEntity.builder()
                        .attachment(attachment)
                        .supplierName(result.supplierName())
                        .supplierCnpj(result.supplierCnpj())
                        .receiptDate(result.receiptDate())
                        .totalAmount(result.totalAmount())
                        .build());
            }
        }

        attachment.setStatus(AttachmentStatus.OCR_COMPLETED);
        attachmentRepository.save(attachment);
    }

    // ── EXCEL REPORT ──────────────────────────────────────────────────────────

    private void processExcelReport(AttachmentEntity attachment, byte[] file) {
        attachment.setStatus(AttachmentStatus.PROCESSING);
        attachmentRepository.save(attachment);

        if (attachment.getExpense() == null) {
            throw new IllegalStateException(
                    "Attachment %s has no expense linked — cannot process Excel report".formatted(attachment.getId()));
        }
        if (attachment.getExpense().getAccountability() == null) {
            throw new IllegalStateException(
                    "Expense %s has no accountability linked — cannot process Excel report".formatted(
                            attachment.getExpense().getId()));
        }

        List<ExcelReportRow> rows = excelProcessingService.processExcel(file);
        AccountabilityEntity accountability = attachment.getExpense().getAccountability();

        int saved = 0;
        for (ExcelReportRow row : rows) {

            categoryRepository.findByNameIgnoreCase(row.accountDescription())
                    .orElseGet(() -> {
                        log.info("Categoria '{}' não encontrada — criando automaticamente",
                                row.accountDescription());
                        return categoryRepository.save(
                                CategoryEntity.builder()
                                        .name(row.accountDescription())
                                        .description("Criada automaticamente via importação de relatório")
                                        .isActive(true)
                                        .build()
                        );
                    });

            reportDetailRepository.save(AccountabilityReportDetailsEntity.builder()
                    .accountability(accountability)
                    .excelStatus(row.status())
                    .supplierName(row.supplierName())
                    .documentNumber(row.documentNumber())
                    .emissionDate(row.emissionDate())
                    .realizationDate(row.realizationDate())
                    .netEmissionValue(row.netEmissionValue())
                    .build());

            saved++;
        }

        log.info("Excel report processed: {} linhas importadas.", saved);

        attachment.setStatus(AttachmentStatus.VALIDATED);
        attachmentRepository.save(attachment);

        // Re-matching: após o Excel ser persistido, reavalia todos os documentos
        // OCR já processados para corrigir a race condition.
        documentMatchingService.rematchDocumentsForAccountability(accountability.getId());
    }
}
