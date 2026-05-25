package com.domanitech.accountability.modules.identity.authentication.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class JwtUtilTest {

    private JwtUtil jwtUtil;

    private static final String ACCESS_SECRET  = "access-secret-key-that-is-at-least-32-bytes!";
    private static final String REFRESH_SECRET = "refresh-secret-key-that-is-at-least-32-bytes!";
    private static final String ADMIN_SECRET   = "admin-secret-key-that-is-at-least-32-bytes!!";
    private static final long   ACCESS_EXP     = 3_600_000L;
    private static final long   REFRESH_EXP    = 86_400_000L;
    private static final long   ADMIN_EXP      = 3_600_000L;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "accessSecret",     ACCESS_SECRET);
        ReflectionTestUtils.setField(jwtUtil, "refreshSecret",    REFRESH_SECRET);
        ReflectionTestUtils.setField(jwtUtil, "adminSecret",      ADMIN_SECRET);
        ReflectionTestUtils.setField(jwtUtil, "accessExpiration",  ACCESS_EXP);
        ReflectionTestUtils.setField(jwtUtil, "refreshExpiration", REFRESH_EXP);
        ReflectionTestUtils.setField(jwtUtil, "adminExpiration",   ADMIN_EXP);
        jwtUtil.init();
    }

    // ── Access token ──────────────────────────────────────────────────────────

    @Test
    void generateAccessToken_returnsNonBlankToken() {
        assertThat(jwtUtil.generateAccessToken("user@test.com")).isNotBlank();
    }

    @Test
    void extractEmailFromAccessToken_returnsOriginalEmail() {
        String email = "user@test.com";
        String token = jwtUtil.generateAccessToken(email);
        assertThat(jwtUtil.extractEmailFromAccessToken(token)).isEqualTo(email);
    }

    @Test
    void validateAccessToken_withValidToken_returnsTrue() {
        String token = jwtUtil.generateAccessToken("user@test.com");
        assertThat(jwtUtil.validateAccessToken(token)).isTrue();
    }

    @Test
    void validateAccessToken_withGarbage_returnsFalse() {
        assertThat(jwtUtil.validateAccessToken("not.a.valid.token")).isFalse();
    }

    @Test
    void validateAccessToken_withRefreshToken_returnsFalse() {
        String refreshToken = jwtUtil.generateRefreshToken("user@test.com");
        assertThat(jwtUtil.validateAccessToken(refreshToken)).isFalse();
    }

    // ── Refresh token ─────────────────────────────────────────────────────────

    @Test
    void generateRefreshToken_returnsNonBlankToken() {
        assertThat(jwtUtil.generateRefreshToken("user@test.com")).isNotBlank();
    }

    @Test
    void extractEmailFromRefreshToken_returnsOriginalEmail() {
        String email = "refresh@test.com";
        String token = jwtUtil.generateRefreshToken(email);
        assertThat(jwtUtil.extractEmailFromRefreshToken(token)).isEqualTo(email);
    }

    @Test
    void validateRefreshToken_withValidToken_returnsTrue() {
        String token = jwtUtil.generateRefreshToken("user@test.com");
        assertThat(jwtUtil.validateRefreshToken(token)).isTrue();
    }

    @Test
    void validateRefreshToken_withGarbage_returnsFalse() {
        assertThat(jwtUtil.validateRefreshToken("garbage")).isFalse();
    }

    @Test
    void validateRefreshToken_withAccessToken_returnsFalse() {
        String accessToken = jwtUtil.generateAccessToken("user@test.com");
        assertThat(jwtUtil.validateRefreshToken(accessToken)).isFalse();
    }

    @Test
    void extractExpirationFromRefreshToken_returnsInstantInFuture() {
        String token = jwtUtil.generateRefreshToken("user@test.com");
        Instant expiration = jwtUtil.extractExpirationFromRefreshToken(token);
        assertThat(expiration).isAfter(Instant.now());
    }

    // ── Admin token ───────────────────────────────────────────────────────────

    @Test
    void generateAdminToken_returnsNonBlankToken() {
        assertThat(jwtUtil.generateAdminToken("admin@test.com")).isNotBlank();
    }

    @Test
    void validateAdminToken_withValidAdminToken_returnsTrue() {
        String token = jwtUtil.generateAdminToken("admin@test.com");
        assertThat(jwtUtil.validateAdminToken(token)).isTrue();
    }

    @Test
    void validateAdminToken_withRegularAccessToken_returnsFalse() {
        String token = jwtUtil.generateAccessToken("user@test.com");
        assertThat(jwtUtil.validateAdminToken(token)).isFalse();
    }

    @Test
    void extractEmailFromAdminToken_returnsOriginalEmail() {
        String email = "admin@test.com";
        String token = jwtUtil.generateAdminToken(email);
        assertThat(jwtUtil.extractEmailFromAdminToken(token)).isEqualTo(email);
    }

    // ── Distinctness ──────────────────────────────────────────────────────────

    @Test
    void accessAndRefreshTokensForSameEmail_areDifferent() {
        String email = "user@test.com";
        assertThat(jwtUtil.generateAccessToken(email))
                .isNotEqualTo(jwtUtil.generateRefreshToken(email));
    }
}
