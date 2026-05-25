package com.domanitech.accountability.modules.help.mapper;

import com.domanitech.accountability.modules.help.entity.HelpArticleEntity;
import com.domanitech.accountability.modules.help.request.CreateHelpArticleRequest;
import com.domanitech.accountability.modules.help.response.HelpArticleResponse;

public class HelpArticleMapper {

    public static HelpArticleEntity toEntity(CreateHelpArticleRequest req) {
        return HelpArticleEntity.builder()
                .title(req.title())
                .content(req.content())
                .category(req.category())
                .published(req.published())
                .displayOrder(req.displayOrder())
                .build();
    }

    public static HelpArticleResponse toResponse(HelpArticleEntity entity) {
        return HelpArticleResponse.builder()
                .id(entity.getId())
                .title(entity.getTitle())
                .content(entity.getContent())
                .category(entity.getCategory())
                .published(entity.isPublished())
                .displayOrder(entity.getDisplayOrder())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}
