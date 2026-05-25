package com.domanitech.accountability.modules.identity.access.repository;

import com.domanitech.accountability.modules.identity.access.entity.AccessEntity;
import com.domanitech.accountability.modules.identity.access.enums.AccessStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AccessRepository extends JpaRepository<AccessEntity, UUID> {

    List<AccessEntity> findAllByOrderByCreatedAtDesc();

    List<AccessEntity> findByStatusOrderByCreatedAtDesc(AccessStatus status);
}
