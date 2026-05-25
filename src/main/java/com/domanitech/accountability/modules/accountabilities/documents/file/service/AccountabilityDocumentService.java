package com.domanitech.accountability.modules.accountabilities.documents.file.service;

import com.domanitech.accountability.infrastructure.messaging.event.AccountabilityDocumentUploadedEvent;
import com.domanitech.accountability.infrastructure.storage.service.StorageService;
import com.domanitech.accountability.modules.accountabilities.details.entity.AccountabilityReportDetailsEntity;
import com.domanitech.accountability.modules.accountabilities.details.repository.AccountabilityReportDetailsRepository;
import com.domanitech.accountability.modules.accountabilities.documents.file.entity.AccountabilityDocumentEntity;
import com.domanitech.accountability.modules.accountabilities.documents.folder.entity.AccountabilityFolderEntity;
import com.domanitech.accountability.modules.accountabilities.documents.file.enums.AccountabilityDocumentStatus;
import com.domanitech.accountability.modules.accountabilities.documents.file.enums.AccountabilityDocumentType;
import com.domanitech.accountability.modules.accountabilities.documents.file.mapper.AccountabilityDocumentMapper;
import com.domanitech.accountability.modules.accountabilities.documents.file.entity.AccountabilityDocumentOcrDetailsEntity;
import com.domanitech.accountability.modules.accountabilities.documents.file.repository.AccountabilityDocumentOcrRepository;
import com.domanitech.accountability.modules.accountabilities.documents.file.repository.AccountabilityDocumentRepository;
import com.domanitech.accountability.modules.accountabilities.documents.file.repository.DocumentFlagRepository;
import com.domanitech.accountability.modules.accountabilities.documents.folder.repository.AccountabilityFolderRepository;
import com.domanitech.accountability.modules.accountabilities.documents.file.response.DocumentResponse;
import com.domanitech.accountability.modules.accountabilities.documents.file.response.DocumentReviewResponse;
import com.domanitech.accountability.modules.identity.user.entity.UserEntity;
import com.domanitech.accountability.modules.identity.user.repository.UserRepository;
import com.domanitech.accountability.shared.exception.http.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Serviço responsável pelo gerenciamento de documentos físicos (arquivos) de uma accountability.
 * Contempla upload com validação de tipo e tamanho, listagem por pasta, exclusão e vinculação
 * de documentos a linhas de relatório conciliadas.
 */
@Service
@RequiredArgsConstructor
public class AccountabilityDocumentService {

    private static final long   MAX_FILE_SIZE_BYTES = 20 * 1024 * 1024; // 20 MB
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "application/pdf",
            "image/jpeg",
            "image/png",
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", // xlsx
            "application/vnd.ms-excel"  // xls
    );

    private final AccountabilityDocumentRepository repository;
    private final AccountabilityFolderRepository folderRepository;
    private final AccountabilityReportDetailsRepository reportDetailsRepository;
    private final UserRepository userRepository;
    private final StorageService storageService;
    private final ApplicationEventPublisher eventPublisher;
    private final AccountabilityDocumentOcrRepository ocrRepository;
    private final DocumentFlagRepository flagRepository;

    /**
     * Realiza o upload de um documento para uma pasta de accountability.
     * Valida o tamanho (máx. 20 MB) e o tipo de conteúdo (PDF, JPEG, PNG, XLSX, XLS).
     * Após o armazenamento, publica um evento {@code AccountabilityDocumentUploadedEvent}
     * para disparo do processamento OCR assíncrono.
     *
     * @param folderId  identificador UUID da pasta de destino
     * @param file      arquivo enviado pelo cliente
     * @param type      tipo de documento (NOTA_FISCAL, RECEIPT, BANK_STATEMENT, SUPPORTING_DOCUMENT)
     * @param userEmail e-mail do usuário que está realizando o upload
     * @return representação do documento salvo
     * @throws IllegalArgumentException se o arquivo estiver vazio, exceder o tamanho ou tiver tipo não permitido
     * @throws NotFoundException        se o usuário ou a pasta não forem encontrados
     */
    @Transactional
    public DocumentResponse upload(UUID folderId, MultipartFile file,
                                   AccountabilityDocumentType type, String userEmail) {
        if (file.isEmpty()) throw new IllegalArgumentException("File is empty");

        if (file.getSize() > MAX_FILE_SIZE_BYTES)
            throw new IllegalArgumentException(
                    "Arquivo excede o tamanho máximo permitido de 20 MB");

        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType))
            throw new IllegalArgumentException(
                    "Tipo de arquivo não permitido: " + contentType +
                    ". Formatos aceitos: PDF, JPEG, PNG, XLSX");

        UserEntity user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new NotFoundException("User not found"));

        AccountabilityFolderEntity folder = folderRepository.findById(folderId)
                .orElseThrow(() -> new NotFoundException("Folder not found"));

        String extension = getExtension(file.getOriginalFilename());
        String fileName  = UUID.randomUUID() + extension;
        String path      = "accountability-docs/" + folderId + "/" + getTypePath(type) + "/" + fileName;

        String storagePath = storageService.upload(path, file);

        AccountabilityDocumentEntity document = AccountabilityDocumentEntity.builder()
                .folder(folder)
                .documentType(type)
                .status(AccountabilityDocumentStatus.UPLOADED)
                .storagePath(storagePath)
                .fileUrl(storageService.buildUrl(storagePath))
                .fileName(file.getOriginalFilename() != null ? file.getOriginalFilename() : fileName)
                .contentType(file.getContentType())
                .fileSize(file.getSize())
                .createdBy(user.getId())
                .build();

        AccountabilityDocumentEntity saved = repository.save(document);

        // Publica evento Spring — o Relay só encaminha ao RabbitMQ após o commit,
        // garantindo que o consumer consiga fazer findById() sem NotFoundException.
        eventPublisher.publishEvent(AccountabilityDocumentUploadedEvent.builder()
                .documentId(saved.getId())
                .filePath(storagePath)
                .contentType(file.getContentType())
                .documentType(type)
                .build());

        return AccountabilityDocumentMapper.toResponse(saved);
    }

    /**
     * Retorna todos os documentos pertencentes a uma pasta.
     *
     * @param folderId identificador UUID da pasta
     * @return lista de documentos contidos na pasta
     * @throws NotFoundException se a pasta não for encontrada
     */
    @Transactional(readOnly = true)
    public List<DocumentResponse> findByFolder(UUID folderId) {
        if (!folderRepository.existsById(folderId)) {
            throw new NotFoundException("Folder not found");
        }
        return repository.findByFolderId(folderId)
                .stream()
                .map(AccountabilityDocumentMapper::toResponse)
                .toList();
    }

    /**
     * Remove um documento de uma pasta, excluindo também o arquivo do storage.
     *
     * @param folderId   identificador UUID da pasta que contém o documento
     * @param documentId identificador UUID do documento a ser excluído
     * @throws NotFoundException se a pasta ou o documento não forem encontrados
     */
    @Transactional
    public void delete(UUID folderId, UUID documentId) {
        if (!folderRepository.existsById(folderId)) {
            throw new NotFoundException("Folder not found");
        }
        AccountabilityDocumentEntity doc = repository.findById(documentId)
                .orElseThrow(() -> new NotFoundException("Document not found"));

        storageService.delete(doc.getStoragePath());
        repository.delete(doc);
    }

    /**
     * Retorna todos os documentos de uma accountability (em todas as suas pastas),
     * enriquecidos com os dados de OCR e a contagem de flags abertas, para uso na revisão.
     *
     * @param accountabilityId identificador UUID da accountability
     * @return lista de documentos enriquecidos para revisão; vazia se não houver pastas
     */
    @Transactional(readOnly = true)
    public List<DocumentReviewResponse> findByAccountabilityId(UUID accountabilityId) {
        List<UUID> folderIds = folderRepository.findByAccountabilityId(accountabilityId)
                .stream()
                .map(f -> f.getId())
                .toList();

        if (folderIds.isEmpty()) return List.of();

        return repository.findByFolderIdIn(folderIds)
                .stream()
                .map(doc -> {
                    AccountabilityDocumentOcrDetailsEntity ocr =
                            ocrRepository.findByDocumentId(doc.getId()).orElse(null);

                    DocumentReviewResponse.OcrSummary ocrSummary = ocr == null ? null :
                            new DocumentReviewResponse.OcrSummary(
                                    ocr.getSupplierName(),
                                    ocr.getSupplierCnpj(),
                                    ocr.getDocumentNumber(),
                                    ocr.getDocumentDate(),
                                    ocr.getTotalAmount(),
                                    ocr.getNetAmount()
                            );

                    long openFlags = flagRepository.countByDocumentIdAndResolvedAtIsNull(doc.getId());

                    return new DocumentReviewResponse(
                            doc.getId(),
                            doc.getFolder().getId(),
                            doc.getFolder().getName(),
                            doc.getDocumentType(),
                            doc.getStatus(),
                            doc.getFileName(),
                            doc.getFileUrl(),
                            doc.getContentType(),
                            doc.getFileSize(),
                            doc.getCreatedBy(),
                            doc.getCreatedAt(),
                            doc.isHasDocument(),
                            ocrSummary,
                            openFlags
                    );
                })
                .toList();
    }

    /**
     * Marca um documento como vinculado a uma linha do relatório Excel (conciliação manual).
     * Atualiza o status de reconciliação da linha para "Conciliado" caso ainda não esteja.
     *
     * @param documentId   identificador UUID do documento
     * @param reportLineId identificador UUID da linha do relatório a ser vinculada
     * @throws NotFoundException se o documento ou a linha do relatório não forem encontrados
     */
    @Transactional
    public void markMatchedToReportLine(UUID documentId, UUID reportLineId) {
        AccountabilityDocumentEntity doc = repository.findById(documentId)
                .orElseThrow(() -> new NotFoundException("Document not found"));
        doc.setHasDocument(true);
        doc.setMatchedReportLineId(reportLineId);
        repository.save(doc);

        AccountabilityReportDetailsEntity line = reportDetailsRepository.findById(reportLineId)
                .orElseThrow(() -> new NotFoundException("Report line not found"));
        if (!"Conciliado".equals(line.getReconciliationStatus())) {
            line.setReconciliationStatus("Conciliado");
            reportDetailsRepository.save(line);
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private String getExtension(String fileName) {
        if (fileName == null || !fileName.contains(".")) return "";
        return fileName.substring(fileName.lastIndexOf("."));
    }

    private String getTypePath(AccountabilityDocumentType type) {
        return switch (type) {
            case NOTA_FISCAL        -> "notas-fiscais";
            case RECEIPT            -> "recibos";
            case BANK_STATEMENT     -> "extratos";
            case SUPPORTING_DOCUMENT -> "documentos-suporte";
        };
    }
}
