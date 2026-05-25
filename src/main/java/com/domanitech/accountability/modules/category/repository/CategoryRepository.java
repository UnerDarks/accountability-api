package com.domanitech.accountability.modules.category.repository;

import com.domanitech.accountability.modules.category.entity.CategoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface CategoryRepository extends JpaRepository<CategoryEntity, UUID> {
    boolean existsByName(String name);
    Optional<CategoryEntity> findByNameIgnoreCase(String name);
}
