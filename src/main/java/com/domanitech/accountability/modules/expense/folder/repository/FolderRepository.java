package com.domanitech.accountability.modules.expense.folder.repository;

import com.domanitech.accountability.modules.expense.folder.entity.FolderEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface FolderRepository extends JpaRepository<FolderEntity, UUID> {

    List<FolderEntity> findByExpenseId(UUID expenseId);

    List<FolderEntity> findByParentId(UUID parentId);

    boolean existsByNameAndExpenseId(String name, UUID expenseId);
}
