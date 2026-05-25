package com.domanitech.accountability.modules.reviews.flag.repository;

import com.domanitech.accountability.modules.reviews.flag.entity.ExpenseFlagEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface FlagRepository extends JpaRepository<ExpenseFlagEntity, UUID> {

    List<ExpenseFlagEntity> findByExpenseId(UUID expenseId);
}
