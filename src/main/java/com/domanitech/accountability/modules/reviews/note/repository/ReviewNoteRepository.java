package com.domanitech.accountability.modules.reviews.note.repository;

import com.domanitech.accountability.modules.reviews.note.entity.ReviewNoteEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ReviewNoteRepository extends JpaRepository<ReviewNoteEntity, UUID> {

    List<ReviewNoteEntity> findByReviewIdOrderByCreatedAtAsc(UUID reviewId);

    long countByReviewId(UUID reviewId);
}
