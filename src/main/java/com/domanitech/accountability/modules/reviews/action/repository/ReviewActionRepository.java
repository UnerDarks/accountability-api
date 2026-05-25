package com.domanitech.accountability.modules.reviews.action.repository;

import com.domanitech.accountability.modules.reviews.action.entity.ReviewActionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ReviewActionRepository extends JpaRepository<ReviewActionEntity, UUID> {

    List<ReviewActionEntity> findByAccountabilityIdOrderByCreatedAtAsc(UUID accountabilityId);
}
