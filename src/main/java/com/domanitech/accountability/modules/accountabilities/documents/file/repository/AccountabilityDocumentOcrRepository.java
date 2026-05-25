package com.domanitech.accountability.modules.accountabilities.documents.file.repository;

import com.domanitech.accountability.modules.accountabilities.documents.file.entity.AccountabilityDocumentOcrDetailsEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AccountabilityDocumentOcrRepository
        extends JpaRepository<AccountabilityDocumentOcrDetailsEntity, UUID> {

    Optional<AccountabilityDocumentOcrDetailsEntity> findByDocumentId(UUID documentId);
    Optional<AccountabilityDocumentOcrDetailsEntity> findBySupplierName(String supplierName);
    Optional<AccountabilityDocumentOcrDetailsEntity> findByDocumentNumber(String documentNumber);

    /** Busca OCR de múltiplos documentos em batch — evita N+1 na conciliação. */
    List<AccountabilityDocumentOcrDetailsEntity> findByDocumentIdIn(List<UUID> documentIds);
}
