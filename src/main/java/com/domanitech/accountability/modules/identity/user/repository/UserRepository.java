package com.domanitech.accountability.modules.identity.user.repository;

import com.domanitech.accountability.modules.identity.user.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<UserEntity, UUID> {

    boolean existsByEmail(String email);

    Optional<UserEntity> findByEmail(String email);

    Optional<UserEntity> findBySetupToken(String setupToken);
}
