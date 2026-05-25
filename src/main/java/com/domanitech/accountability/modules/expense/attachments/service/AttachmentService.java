package com.domanitech.accountability.modules.expense.attachments.service;

import com.domanitech.accountability.infrastructure.messaging.event.AttachmentUploadedEvent;
import com.domanitech.accountability.infrastructure.messaging.producer.AttachmentProducer;
import com.domanitech.accountability.infrastructure.storage.service.StorageService;
import com.domanitech.accountability.modules.expense.item.entity.ExpenseEntity;
import com.domanitech.accountability.modules.expense.attachments.enums.AttachmentStatus;
import com.domanitech.accountability.modules.expense.attachments.enums.AttachmentType;
import com.domanitech.accountability.modules.expense.item.repository.ExpenseRepository;
import com.domanitech.accountability.modules.expense.attachments.entity.AttachmentEntity;
import com.domanitech.accountability.modules.expense.attachments.mapper.AttachmentMapper;
import com.domanitech.accountability.modules.expense.attachments.repository.AttachmentRepository;
import com.domanitech.accountability.modules.expense.attachments.response.AttachmentResponse;
import com.domanitech.accountability.modules.identity.user.entity.UserEntity;
import com.domanitech.accountability.modules.identity.user.repository.UserRepository;
import com.domanitech.accountability.shared.exception.http.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

/**
 * Serviço responsável pelo gerenciamento de anexos de despesas.
 * Coordena o upload de arquivos para o serviço de armazenamento, a persistência dos metadados
 * e o disparo de eventos assíncronos após o upload via mensageria.
 */
@Service
@RequiredArgsConstructor
public class AttachmentService {

    private final ExpenseRepository expenseRepository;
    private final AttachmentRepository repository;
    private final UserRepository userRepository;
    private final StorageService storageService;
    private final AttachmentProducer producer;

    /**
     * Realiza o upload de um arquivo como anexo de uma despesa, persiste os metadados
     * e publica um evento de upload para processamento assíncrono.
     *
     * @param expenseId identificador da despesa à qual o anexo será vinculado
     * @param file      arquivo a ser enviado (não pode estar vazio)
     * @param type      tipo do anexo (ex.: INVOICE, RECEIPT, BANK_STATEMENT, EXCEL_REPORT)
     * @param userEmail e-mail do usuário autenticado que está realizando o upload
     * @return representação do anexo criado
     * @throws RuntimeException  caso o arquivo esteja vazio
     * @throws NotFoundException caso o usuário ou a despesa não sejam encontrados
     */
    @Transactional
    public AttachmentResponse upload(UUID expenseId, MultipartFile file, AttachmentType type, String userEmail) {

        if (file.isEmpty()) {
            throw new RuntimeException("File is empty");
        }

        UserEntity user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new NotFoundException("User not found"));

        ExpenseEntity item = expenseRepository.findById(expenseId)
                .orElseThrow(() -> new NotFoundException("Expense not found."));

        String extension = getExtension(file.getOriginalFilename());

        String fileName = UUID.randomUUID().toString() + extension;

        String path = storageService.upload(
                "expenses/" + expenseId + getPath(type) + "/" + fileName,
                file
        );

        AttachmentEntity attachment = AttachmentEntity.builder()
                .expense(item)
                .type(type)
                .status(AttachmentStatus.UPLOADED)
                .storagePath(path)
                .fileUrl(storageService.buildUrl(path))
                .fileName(fileName)
                .contentType(file.getContentType())
                .fileSize(file.getSize())
                .createdBy(user.getId())
                .build();

        repository.save(attachment);

        AttachmentUploadedEvent event = AttachmentUploadedEvent.builder()
                .attachmentId(attachment.getId())
                .filePath(path)
                .type(type)
                .build();


        producer.send(event);

        return AttachmentMapper.toResponse(attachment);

    }

    /**
     * Retorna todos os anexos vinculados a uma despesa específica.
     *
     * @param expenseId identificador da despesa
     * @return lista de anexos da despesa
     * @throws NotFoundException caso a despesa não seja encontrada
     */
    @Transactional(readOnly = true)
    public List<AttachmentResponse> findAll(UUID expenseId) {

        if (!expenseRepository.existsById(expenseId)) {
            throw new NotFoundException("Expense not found.");
        }

        return repository.findAllByExpenseId(expenseId)
                .stream()
                .map(AttachmentMapper::toResponse)
                .toList();
    }

    /**
     * Remove um anexo do armazenamento e do banco de dados.
     *
     * @param expenseId     identificador da despesa proprietária do anexo
     * @param attachmentsId identificador do anexo a ser excluído
     * @throws NotFoundException caso a despesa ou o anexo não sejam encontrados
     */
    @Transactional
    public void delete(UUID expenseId, UUID attachmentsId) {

        if (!expenseRepository.existsById(expenseId)) {
            throw new NotFoundException("Expense not found.");
        }

        AttachmentEntity attachment = repository.findById(attachmentsId)
                .orElseThrow(() -> new NotFoundException("Attachment not found."));

        storageService.delete(attachment.getStoragePath());

        repository.delete(attachment);
    }

    private String getExtension(String fileName) {
        if (fileName == null || !fileName.contains(".")) {
            return "";
        }

        return fileName.substring(fileName.lastIndexOf("."));
    }


    private String getPath(AttachmentType type) {
        return switch (type) {
            case INVOICE -> "/invoices";
            case RECEIPT -> "/receipts";
            case BANK_STATEMENT -> "/bank-statements";
            case EXCEL_REPORT -> "/reports";
        };
    }
}
