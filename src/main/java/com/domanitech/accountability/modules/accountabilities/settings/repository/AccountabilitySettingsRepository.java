package com.domanitech.accountability.modules.accountabilities.settings.repository;

import com.domanitech.accountability.modules.accountabilities.settings.entity.AccountabilitySettingsEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface AccountabilitySettingsRepository extends JpaRepository<AccountabilitySettingsEntity, UUID> {
    Optional<AccountabilitySettingsEntity> findByAccountabilityId(UUID accountabilityId);
}
