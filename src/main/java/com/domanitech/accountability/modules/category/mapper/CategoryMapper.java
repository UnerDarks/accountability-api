package com.domanitech.accountability.modules.category.mapper;

import com.domanitech.accountability.modules.category.entity.CategoryEntity;
import com.domanitech.accountability.modules.category.request.CreateCategoryRequest;
import com.domanitech.accountability.modules.category.request.UpdateCategoryRequest;
import com.domanitech.accountability.modules.category.response.CategoryResponse;

public class CategoryMapper {

    private CategoryMapper() {}

    public static CategoryEntity toEntity(CreateCategoryRequest req) {
        return CategoryEntity.builder()
                .name(req.name())
                .description(req.description())
                .isActive(true)
                .build();
    }

    public static CategoryResponse toResponse(CategoryEntity entity) {
        return CategoryResponse.builder()
                .id(entity.getId())
                .name(entity.getName())
                .description(entity.getDescription())
                .isActive(entity.isActive())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    public static void updateEntity(UpdateCategoryRequest req, CategoryEntity entity) {
        entity.setName(req.name());
        entity.setDescription(req.description());
    }
}
