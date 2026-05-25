package com.domanitech.accountability.modules.accountabilities.documents.folder.mapper;

import com.domanitech.accountability.modules.accountabilities.documents.folder.entity.AccountabilityFolderEntity;
import com.domanitech.accountability.modules.accountabilities.documents.folder.response.FolderResponse;

public class AccountabilityFolderMapper {

    public static FolderResponse toResponse(AccountabilityFolderEntity entity) {
        return FolderResponse.builder()
            .id(entity.getId())
            .accountabilityId(entity.getAccountability().getId())
            .parentId(entity.getParent() != null ? entity.getParent().getId() : null)
            .name(entity.getName())
            .documentCount(entity.getDocuments() != null ? entity.getDocuments().size() : 0)
            .childCount(entity.getChildren() != null ? entity.getChildren().size() : 0)
            .createdAt(entity.getCreatedAt())
            .build();
    }
}
