package com.domanitech.accountability.modules.accountabilities.documents.file.repository;

import com.domanitech.accountability.modules.accountabilities.documents.file.entity.DocumentFlagEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DocumentFlagRepository extends JpaRepository<DocumentFlagEntity, UUID> {

    List<DocumentFlagEntity> findByDocumentIdOrderByCreatedAtAsc(UUID documentId);

    long countByDocumentIdAndResolvedAtIsNull(UUID documentId);

    boolean existsByDocumentIdAndResolvedAtIsNull(UUID documentId);

    /** Busca todas as flags abertas de múltiplos documentos em batch — usado pelo Score de Risco. */
    List<DocumentFlagEntity> findByDocumentIdInAndResolvedAtIsNull(List<UUID> documentIds);
}
