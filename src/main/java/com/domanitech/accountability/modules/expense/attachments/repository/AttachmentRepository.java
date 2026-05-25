package com.domanitech.accountability.modules.expense.attachments.repository;

import com.domanitech.accountability.modules.expense.attachments.entity.AttachmentEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AttachmentRepository extends JpaRepository<AttachmentEntity, UUID> {

    List<AttachmentEntity> findAllByExpenseId(UUID expenseId);
}
