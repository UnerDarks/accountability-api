package com.domanitech.accountability.modules.identity.authentication.service;

import com.domanitech.accountability.modules.identity.authentication.entity.TokenBlacklistEntity;
import com.domanitech.accountability.modules.identity.authentication.repository.TokenBlacklistRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;

/**
 * Serviço responsável pelo gerenciamento da blacklist de tokens JWT, permitindo revogar
 * access tokens e refresh tokens após o logout e removendo automaticamente os registros expirados.
 */
@Service
@RequiredArgsConstructor
public class TokenBlacklistService {

    private final TokenBlacklistRepository repository;

    /**
     * Adiciona um token à blacklist armazenando seu hash SHA-256 para evitar reuso.
     * Caso o token já esteja na blacklist, a operação é ignorada.
     *
     * @param token     o token JWT a ser revogado
     * @param expiresAt instante de expiração do token, usado para limpeza futura
     */
    public void blacklist(String token, Instant expiresAt) {
        String hash = sha256(token);
        if (!repository.existsByTokenHash(hash)) {
            repository.save(
                TokenBlacklistEntity.builder()
                    .tokenHash(hash)
                    .expiresAt(expiresAt)
                    .build()
            );
        }
    }

    /**
     * Verifica se um token JWT está na blacklist comparando seu hash SHA-256.
     *
     * @param token o token JWT a ser verificado
     * @return {@code true} se o token estiver revogado; {@code false} caso contrário
     */
    public boolean isBlacklisted(String token) {
        return repository.existsByTokenHash(sha256(token));
    }

    /**
     * Remove diariamente às 03:00 todos os registros de tokens expirados da blacklist,
     * evitando acúmulo desnecessário de dados no banco.
     */
    @Scheduled(cron = "0 0 3 * * *")
    public void purgeExpired() {
        repository.deleteExpired(Instant.now());
    }

    private String sha256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}
