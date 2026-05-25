package com.domanitech.accountability.modules.identity.permission.repository;

import com.domanitech.accountability.modules.identity.permission.entity.PermissionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PermissionRepository extends JpaRepository<PermissionEntity, UUID> {

    Optional<PermissionEntity> findByModuleAndResourceAndAction(
            String module,
            String resource,
            String action
    );
}
