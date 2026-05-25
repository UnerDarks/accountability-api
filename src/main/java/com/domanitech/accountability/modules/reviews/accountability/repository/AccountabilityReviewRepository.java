package com.domanitech.accountability.modules.reviews.accountability.repository;

import com.domanitech.accountability.modules.reviews.accountability.entity.AccountabilityReviewEntity;
import com.domanitech.accountability.modules.reviews.accountability.enums.AccountabilityReviewStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AccountabilityReviewRepository
        extends JpaRepository<AccountabilityReviewEntity, UUID> {

    List<AccountabilityReviewEntity> findByAccountabilityIdOrderByCreatedAtAsc(UUID accountabilityId);

    boolean existsByAccountabilityIdAndStatusIn(
            UUID accountabilityId,
            List<AccountabilityReviewStatus> statuses
    );

    Optional<AccountabilityReviewEntity> findFirstByAccountabilityIdAndStatus(
            UUID accountabilityId,
            AccountabilityReviewStatus status
    );
}
