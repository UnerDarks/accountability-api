package com.domanitech.accountability.modules.accountabilities.documents.file.mapper;

import com.domanitech.accountability.modules.accountabilities.documents.file.entity.AccountabilityDocumentEntity;
import com.domanitech.accountability.modules.accountabilities.documents.file.response.DocumentResponse;

public class AccountabilityDocumentMapper {

    private AccountabilityDocumentMapper() {}

    public static DocumentResponse toResponse(AccountabilityDocumentEntity entity) {
        return DocumentResponse.builder()
                .id(entity.getId())
                .folderId(entity.getFolder().getId())
                .documentType(entity.getDocumentType())
                .status(entity.getStatus())
                .fileUrl(entity.getFileUrl())
                .fileName(entity.getFileName())
                .contentType(entity.getContentType())
                .fileSize(entity.getFileSize())
                .createdBy(entity.getCreatedBy())
                .createdAt(entity.getCreatedAt())
                .hasDocument(entity.isHasDocument())
                .build();
    }
}
