package com.domanitech.accountability.modules.identity.role.repository;

import com.domanitech.accountability.modules.identity.role.entity.RolePermission;
import com.domanitech.accountability.modules.identity.role.entity.RolePermissionId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface RolePermissionRepository extends JpaRepository<RolePermission, RolePermissionId> {

    /** Carrega RolePermission + PermissionEntity em uma única query — evita N+1. */
    @Query("SELECT rp FROM RolePermission rp JOIN FETCH rp.permission WHERE rp.role.id = :roleId")
    List<RolePermission> findByRole_Id(@Param("roleId") UUID roleId);

    boolean existsByRole_IdAndPermission_Id(UUID roleId, UUID permissionId);

    void deleteByRole_IdAndPermission_Id(UUID roleId, UUID permissionId);
}