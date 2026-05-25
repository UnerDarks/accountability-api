package com.domanitech.accountability.modules.accountabilities.documents.file.repository;

import com.domanitech.accountability.modules.accountabilities.documents.file.entity.AccountabilityDocumentEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface AccountabilityDocumentRepository extends JpaRepository<AccountabilityDocumentEntity, UUID> {
    List<AccountabilityDocumentEntity> findByFolderId(UUID folderId);
    List<AccountabilityDocumentEntity> findByFolderIdIn(List<UUID> folderIds);
    List<AccountabilityDocumentEntity> findByMatchedReportLineIdIn(List<UUID> reportLineIds);
}
