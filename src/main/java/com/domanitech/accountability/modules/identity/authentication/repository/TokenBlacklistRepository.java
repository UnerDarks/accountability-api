package com.domanitech.accountability.modules.identity.authentication.repository;

import com.domanitech.accountability.modules.identity.authentication.entity.TokenBlacklistEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

public interface TokenBlacklistRepository extends JpaRepository<TokenBlacklistEntity, UUID> {

    boolean existsByTokenHash(String tokenHash);

    @Modifying
    @Transactional
    @Query("DELETE FROM TokenBlacklistEntity t WHERE t.expiresAt < :now")
    void deleteExpired(Instant now);
}
