package com.domanitech.accountability.modules.identity.user.repository;

import com.domanitech.accountability.modules.identity.user.entity.UserRoleEntity;
import com.domanitech.accountability.modules.identity.user.entity.UserRoleId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface UserRoleRepository extends JpaRepository<UserRoleEntity, UserRoleId> {

    List<UserRoleEntity> findByUser_Id(UUID userId);

    boolean existsByUser_IdAndRole_Id(UUID userId, UUID roleId);

    void deleteByUser_IdAndRole_Id(UUID userId, UUID roleId);
}
