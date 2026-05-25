package com.domanitech.accountability.modules.accountabilities.documents.folder.repository;

import com.domanitech.accountability.modules.accountabilities.documents.folder.entity.AccountabilityFolderEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface AccountabilityFolderRepository extends JpaRepository<AccountabilityFolderEntity, UUID> {
    List<AccountabilityFolderEntity> findByAccountabilityIdAndParentIsNull(UUID accountabilityId);
    List<AccountabilityFolderEntity> findByAccountabilityId(UUID accountabilityId);
    List<AccountabilityFolderEntity> findByParentId(UUID parentId);
    boolean existsByAccountabilityIdAndNameAndParentIsNull(UUID accountabilityId, String name);
    boolean existsByParentIdAndName(UUID parentId, String name);
}
