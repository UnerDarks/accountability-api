package com.domanitech.accountability.modules.accountabilities.core.repository;

import com.domanitech.accountability.modules.accountabilities.core.entity.AccountabilityEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AccountabilityRepository
        extends JpaRepository<AccountabilityEntity, UUID> {

    boolean existsByTitle(String title);
    boolean existsByCode(String code);

    List<AccountabilityEntity> findByUser_IdAndDeletedAtIsNull(UUID userId);
}
