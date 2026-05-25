package com.domanitech.accountability.modules.accountabilities.documents.link.repository;

import com.domanitech.accountability.modules.accountabilities.documents.link.entity.DocumentLinkEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DocumentLinkRepository extends JpaRepository<DocumentLinkEntity, UUID> {

    List<DocumentLinkEntity> findByAccountabilityId(UUID accountabilityId);

    boolean existsByNotaFiscalIdAndReceiptId(UUID notaFiscalId, UUID receiptId);
}
