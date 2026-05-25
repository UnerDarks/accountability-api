package com.domanitech.accountability.modules.expense.item.repository;

import com.domanitech.accountability.modules.expense.item.entity.ExpenseEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ExpenseRepository
        extends JpaRepository<ExpenseEntity, UUID> {

    boolean existsByDescription(String description);

    long countByAccountabilityId(UUID accountabilityId);

    List<ExpenseEntity> findByAccountabilityId(UUID accountabilityId);

}
