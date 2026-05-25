package com.domanitech.accountability.modules.reviews.verification.repository;

import com.domanitech.accountability.modules.reviews.verification.entity.DocumentVerificationEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DocumentVerificationRepository extends JpaRepository<DocumentVerificationEntity, UUID> {

    List<DocumentVerificationEntity> findByReviewId(UUID reviewId);

    Optional<DocumentVerificationEntity> findByReviewIdAndDocumentId(UUID reviewId, UUID documentId);

    boolean existsByReviewIdAndDocumentId(UUID reviewId, UUID documentId);

    void deleteByReviewIdAndDocumentId(UUID reviewId, UUID documentId);

    long countByReviewId(UUID reviewId);

    /** Retorna apenas os IDs dos documentos verificados — evita carregar entidades completas. */
    @Query("SELECT v.document.id FROM DocumentVerificationEntity v WHERE v.review.id = :reviewId")
    List<UUID> findDocumentIdsByReviewId(@Param("reviewId") UUID reviewId);
}
