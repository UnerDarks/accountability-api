package com.domanitech.accountability.modules.accountabilities.historic.repository;

import com.domanitech.accountability.modules.accountabilities.historic.entity.AccountabilityHistoricEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AccountabilityHistoricRepository extends JpaRepository<AccountabilityHistoricEntity, UUID> {

    List<AccountabilityHistoricEntity> findByAccountabilityIdOrderByCreatedAtAsc(UUID accountabilityId);
}
