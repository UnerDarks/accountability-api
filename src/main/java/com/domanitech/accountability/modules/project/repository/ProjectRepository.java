package com.domanitech.accountability.modules.project.repository;

import com.domanitech.accountability.modules.project.entity.ProjectEntity;
import com.domanitech.accountability.modules.project.enums.ProjectStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ProjectRepository extends JpaRepository<ProjectEntity, UUID> {
    boolean existsByCode(String code);
    boolean existsByName(String name);
    List<ProjectEntity> findAllByOrderByCreatedAtDesc();
    List<ProjectEntity> findByStatusOrderByCreatedAtDesc(ProjectStatus status);
}
