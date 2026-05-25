package com.domanitech.accountability.modules.accountabilities.comment.repository;

import com.domanitech.accountability.modules.accountabilities.comment.entity.AccountabilityCommentEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AccountabilityCommentRepository extends JpaRepository<AccountabilityCommentEntity, UUID> {

    List<AccountabilityCommentEntity> findByAccountabilityIdOrderByCreatedAtAsc(UUID accountabilityId);

    long countByAccountabilityId(UUID accountabilityId);
}
