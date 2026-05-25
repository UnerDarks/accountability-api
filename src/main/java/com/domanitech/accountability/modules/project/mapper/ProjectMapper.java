package com.domanitech.accountability.modules.project.mapper;

import com.domanitech.accountability.modules.project.entity.ProjectEntity;
import com.domanitech.accountability.modules.project.enums.ProjectStatus;
import com.domanitech.accountability.modules.project.request.CreateProjectRequest;
import com.domanitech.accountability.modules.project.request.UpdateProjectRequest;
import com.domanitech.accountability.modules.project.response.ProjectResponse;

public class ProjectMapper {

    public static ProjectEntity toEntity(CreateProjectRequest req, String code) {
        return ProjectEntity.builder()
                .code(code)
                .name(req.name())
                .description(req.description())
                .status(req.status() != null ? req.status() : ProjectStatus.PLANNING)
                .responsibleName(req.responsibleName())
                .responsibleEmail(req.responsibleEmail())
                .startDate(req.startDate())
                .endDate(req.endDate())
                .budget(req.budget())
                .build();
    }

    public static ProjectResponse toResponse(ProjectEntity entity) {
        return ProjectResponse.builder()
                .id(entity.getId())
                .code(entity.getCode())
                .name(entity.getName())
                .description(entity.getDescription())
                .status(entity.getStatus())
                .responsibleName(entity.getResponsibleName())
                .responsibleEmail(entity.getResponsibleEmail())
                .startDate(entity.getStartDate())
                .endDate(entity.getEndDate())
                .budget(entity.getBudget())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    public static void updateEntity(ProjectEntity entity, UpdateProjectRequest req) {
        entity.setName(req.name());
        entity.setDescription(req.description());
        if (req.status() != null) entity.setStatus(req.status());
        entity.setResponsibleName(req.responsibleName());
        entity.setResponsibleEmail(req.responsibleEmail());
        entity.setStartDate(req.startDate());
        entity.setEndDate(req.endDate());
        entity.setBudget(req.budget());
    }
}
