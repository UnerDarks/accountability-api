package com.domanitech.accountability.modules.identity.authentication.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

/**
 * Componente utilitário para geração, validação e extração de informações de tokens JWT,
 * suportando três tipos distintos: access token, refresh token e admin token.
 */
@Component
public class JwtUtil {

    @Value("${spring.security.jwt.access.secret}")
    private String accessSecret;

    @Value("${spring.security.jwt.refresh.secret}")
    private String refreshSecret;

    @Value("${spring.security.jwt.access.expiration}")
    private long accessExpiration;

    @Value("${spring.security.jwt.refresh.expiration}")
    private long refreshExpiration;

    @Value("${spring.security.jwt.admin.secret}")
    private String adminSecret;

    @Value("${spring.security.jwt.admin.expiration}")
    private long adminExpiration;

    private SecretKey accessKey;
    private SecretKey refreshKey;
    private SecretKey adminKey;

    @PostConstruct
    public void init() {
        this.accessKey = Keys.hmacShaKeyFor(
                accessSecret.getBytes(StandardCharsets.UTF_8)
        );
        this.refreshKey = Keys.hmacShaKeyFor(
                refreshSecret.getBytes(StandardCharsets.UTF_8)
        );
        this.adminKey = Keys.hmacShaKeyFor(
                adminSecret.getBytes(StandardCharsets.UTF_8)
        );
    }

    /**
     * Gera um access token JWT assinado com tempo de expiração configurado via propriedades.
     *
     * @param email e-mail do usuário a ser incluído como subject do token
     * @return access token JWT assinado
     */
    public String generateAccessToken(String email) {

        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + accessExpiration);

        return Jwts.builder()
                .subject(email)
                .issuedAt(now)
                .expiration(expiryDate)
                .signWith(accessKey)
                .compact();
    }

    /**
     * Gera um refresh token JWT assinado com tempo de expiração configurado via propriedades.
     *
     * @param email e-mail do usuário a ser incluído como subject do token
     * @return refresh token JWT assinado
     */
    public String generateRefreshToken(String email) {

        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + refreshExpiration);

        return Jwts.builder()
                .subject(email)
                .issuedAt(now)
                .expiration(expiryDate)
                .signWith(refreshKey)
                .compact();
    }


    /**
     * Extrai o e-mail (subject) de um access token JWT.
     *
     * @param token access token JWT
     * @return e-mail contido no subject do token
     */
    public String extractEmailFromAccessToken(String token) {
        return extractClaims(token, accessKey).getSubject();
    }

    /**
     * Extrai o e-mail (subject) de um refresh token JWT.
     *
     * @param token refresh token JWT
     * @return e-mail contido no subject do token
     */
    public String extractEmailFromRefreshToken(String token) {
        return extractClaims(token, refreshKey).getSubject();
    }

    /**
     * Valida um access token JWT verificando assinatura e expiração.
     *
     * @param token access token JWT a ser validado
     * @return {@code true} se o token for válido; {@code false} caso contrário
     */
    public boolean validateAccessToken(String token) {
        try {
            extractClaims(token, accessKey);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Valida um refresh token JWT verificando assinatura e expiração.
     *
     * @param token refresh token JWT a ser validado
     * @return {@code true} se o token for válido; {@code false} caso contrário
     */
    public boolean validateRefreshToken(String token) {
        try {
            extractClaims(token, refreshKey);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Extrai o instante de expiração de um refresh token JWT.
     *
     * @param token refresh token JWT
     * @return {@link Instant} representando a data/hora de expiração do token
     */
    public Instant extractExpirationFromRefreshToken(String token) {
        return extractClaims(token, refreshKey).getExpiration().toInstant();
    }

    /**
     * Extrai o instante de expiração de um access token JWT.
     *
     * @param token access token JWT
     * @return {@link Instant} representando a data/hora de expiração do token
     */
    public Instant extractExpirationFromAccessToken(String token) {
        return extractClaims(token, accessKey).getExpiration().toInstant();
    }

    // ── Admin token ──────────────────────────────────────────────────────────

    /**
     * Gera um admin token JWT de curta duração com a claim {@code type=admin},
     * emitido após verificação bem-sucedida do TOTP para elevação de privilégios.
     *
     * @param email e-mail do administrador autenticado
     * @return admin token JWT assinado
     */
    public String generateAdminToken(String email) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + adminExpiration);
        return Jwts.builder()
                .subject(email)
                .claim("type", "admin")
                .issuedAt(now)
                .expiration(expiryDate)
                .signWith(adminKey)
                .compact();
    }

    /**
     * Valida um admin token JWT verificando assinatura, expiração e presença da claim {@code type=admin}.
     *
     * @param token admin token JWT a ser validado
     * @return {@code true} se o token for um admin token válido; {@code false} caso contrário
     */
    public boolean validateAdminToken(String token) {
        try {
            Claims claims = extractClaims(token, adminKey);
            return "admin".equals(claims.get("type", String.class));
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Extrai o e-mail (subject) de um admin token JWT.
     *
     * @param token admin token JWT
     * @return e-mail contido no subject do token
     */
    public String extractEmailFromAdminToken(String token) {
        return extractClaims(token, adminKey).getSubject();
    }

    private Claims extractClaims(String token, SecretKey key) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}