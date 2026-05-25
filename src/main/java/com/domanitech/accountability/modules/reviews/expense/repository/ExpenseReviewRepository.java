package com.domanitech.accountability.modules.reviews.expense.repository;

import com.domanitech.accountability.modules.reviews.expense.entity.ExpenseReviewEntity;
import com.domanitech.accountability.modules.reviews.expense.enums.ExpenseReviewStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExpenseReviewRepository extends JpaRepository<ExpenseReviewEntity, UUID> {

    List<ExpenseReviewEntity> findByReviewId(UUID reviewId);

    Optional<ExpenseReviewEntity> findByReviewIdAndExpenseId(UUID reviewId, UUID expenseId);

    int countByReviewIdAndStatus(UUID reviewId, ExpenseReviewStatus status);
}
