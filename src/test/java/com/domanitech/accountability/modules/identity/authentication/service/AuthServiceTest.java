package com.domanitech.accountability.modules.identity.authentication.service;

import com.domanitech.accountability.modules.identity.authentication.request.LoginRequest;
import com.domanitech.accountability.modules.identity.authentication.request.RefreshTokenRequest;
import com.domanitech.accountability.modules.identity.authentication.request.SetPasswordRequest;
import com.domanitech.accountability.modules.identity.authentication.response.LoginResponse;
import com.domanitech.accountability.modules.identity.authentication.security.JwtUtil;
import com.domanitech.accountability.modules.identity.user.entity.UserEntity;
import com.domanitech.accountability.modules.identity.user.repository.UserRepository;
import com.domanitech.accountability.shared.exception.http.ConflictException;
import com.domanitech.accountability.shared.exception.http.ConflictException.UnauthorizedException;
import com.domanitech.accountability.shared.exception.http.ForbiddenException;
import com.domanitech.accountability.shared.exception.http.NotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.mockito.Mockito.times;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private AuthenticationManager authenticationManager;
    @Mock private JwtUtil               jwtUtil;
    @Mock private UserRepository        userRepository;
    @Mock private PasswordEncoder       passwordEncoder;
    @Mock private TokenBlacklistService blacklistService;

    @InjectMocks
    private AuthService authService;

    private static final String EMAIL        = "user@test.com";
    private static final String ACCESS_TOKEN = "access.token.mock";
    private static final String REFRESH_TOKEN = "refresh.token.mock";

    // ── authenticateUser ──────────────────────────────────────────────────────

    @Test
    void authenticateUser_withValidCredentials_returnsTokens() {
        UserDetails userDetails = userDetailsFor(EMAIL);
        Authentication auth = mock(Authentication.class);
        when(auth.getPrincipal()).thenReturn(userDetails);
        when(authenticationManager.authenticate(any())).thenReturn(auth);

        UserEntity user = userEntity(EMAIL, false);
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        when(jwtUtil.generateAccessToken(EMAIL)).thenReturn(ACCESS_TOKEN);
        when(jwtUtil.generateRefreshToken(EMAIL)).thenReturn(REFRESH_TOKEN);

        LoginResponse response = authService.authenticateUser(new LoginRequest(EMAIL, "pass"));

        assertThat(response.accessToken()).isEqualTo(ACCESS_TOKEN);
        assertThat(response.refreshToken()).isEqualTo(REFRESH_TOKEN);
    }

    @Test
    void authenticateUser_whenMustSetPassword_throwsForbiddenException() {
        UserDetails userDetails = userDetailsFor(EMAIL);
        Authentication auth = mock(Authentication.class);
        when(auth.getPrincipal()).thenReturn(userDetails);
        when(authenticationManager.authenticate(any())).thenReturn(auth);

        UserEntity user = userEntity(EMAIL, true);
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.authenticateUser(new LoginRequest(EMAIL, "pass")))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void authenticateUser_whenUserNotFound_throwsNotFoundException() {
        UserDetails userDetails = userDetailsFor(EMAIL);
        Authentication auth = mock(Authentication.class);
        when(auth.getPrincipal()).thenReturn(userDetails);
        when(authenticationManager.authenticate(any())).thenReturn(auth);
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.authenticateUser(new LoginRequest(EMAIL, "pass")))
                .isInstanceOf(NotFoundException.class);
    }

    // ── setupPassword ─────────────────────────────────────────────────────────

    @Test
    void setupPassword_withValidToken_setsPasswordAndReturnsTokens() {
        String setupToken = "valid-setup-token";
        UserEntity user = userEntity(EMAIL, true);
        user.setSetupToken(setupToken);
        user.setSetupTokenExpiresAt(Instant.now().plusSeconds(3600));

        when(userRepository.findBySetupToken(setupToken)).thenReturn(Optional.of(user));
        when(passwordEncoder.encode("newPass")).thenReturn("encoded-newPass");
        when(userRepository.save(any())).thenReturn(user);
        when(jwtUtil.generateAccessToken(EMAIL)).thenReturn(ACCESS_TOKEN);
        when(jwtUtil.generateRefreshToken(EMAIL)).thenReturn(REFRESH_TOKEN);

        LoginResponse response = authService.setupPassword(new SetPasswordRequest(setupToken, "newPass"));

        assertThat(response.accessToken()).isEqualTo(ACCESS_TOKEN);
        assertThat(user.isMustSetPassword()).isFalse();
        assertThat(user.getSetupToken()).isNull();
        verify(userRepository).save(user);
    }

    @Test
    void setupPassword_withInvalidToken_throwsNotFoundException() {
        when(userRepository.findBySetupToken("bad-token")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.setupPassword(new SetPasswordRequest("bad-token", "pass")))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void setupPassword_whenPasswordAlreadySet_throwsConflictException() {
        String setupToken = "token";
        UserEntity user = userEntity(EMAIL, false);

        when(userRepository.findBySetupToken(setupToken)).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.setupPassword(new SetPasswordRequest(setupToken, "pass")))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void setupPassword_whenTokenExpired_throwsConflictException() {
        String setupToken = "expired-token";
        UserEntity user = userEntity(EMAIL, true);
        user.setSetupToken(setupToken);
        user.setSetupTokenExpiresAt(Instant.now().minusSeconds(60));

        when(userRepository.findBySetupToken(setupToken)).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.setupPassword(new SetPasswordRequest(setupToken, "pass")))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("expirou");
    }

    // ── refreshToken ──────────────────────────────────────────────────────────

    @Test
    void refreshToken_withValidToken_returnsNewAccessToken() {
        when(jwtUtil.validateRefreshToken(REFRESH_TOKEN)).thenReturn(true);
        when(blacklistService.isBlacklisted(REFRESH_TOKEN)).thenReturn(false);
        when(jwtUtil.extractEmailFromRefreshToken(REFRESH_TOKEN)).thenReturn(EMAIL);
        when(jwtUtil.generateAccessToken(EMAIL)).thenReturn(ACCESS_TOKEN);

        LoginResponse response = authService.refreshToken(new RefreshTokenRequest(REFRESH_TOKEN));

        assertThat(response.accessToken()).isEqualTo(ACCESS_TOKEN);
        assertThat(response.refreshToken()).isEqualTo(REFRESH_TOKEN);
    }

    @Test
    void refreshToken_withInvalidToken_throwsConflictException() {
        when(jwtUtil.validateRefreshToken("bad")).thenReturn(false);

        assertThatThrownBy(() -> authService.refreshToken(new RefreshTokenRequest("bad")))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void refreshToken_withBlacklistedToken_throwsUnauthorizedException() {
        when(jwtUtil.validateRefreshToken(REFRESH_TOKEN)).thenReturn(true);
        when(blacklistService.isBlacklisted(REFRESH_TOKEN)).thenReturn(true);

        assertThatThrownBy(() -> authService.refreshToken(new RefreshTokenRequest(REFRESH_TOKEN)))
                .isInstanceOf(UnauthorizedException.class);
    }

    // ── logout ────────────────────────────────────────────────────────────────

    @Test
    void logout_blacklistsBothRefreshAndAccessTokens() {
        Instant refreshExp = Instant.now().plusSeconds(86400);
        Instant accessExp  = Instant.now().plusSeconds(900);

        when(jwtUtil.validateRefreshToken(REFRESH_TOKEN)).thenReturn(true);
        when(jwtUtil.extractExpirationFromRefreshToken(REFRESH_TOKEN)).thenReturn(refreshExp);
        when(jwtUtil.validateAccessToken(ACCESS_TOKEN)).thenReturn(true);
        when(jwtUtil.extractExpirationFromAccessToken(ACCESS_TOKEN)).thenReturn(accessExp);

        authService.logout(REFRESH_TOKEN, ACCESS_TOKEN);

        verify(blacklistService).blacklist(REFRESH_TOKEN, refreshExp);
        verify(blacklistService).blacklist(ACCESS_TOKEN, accessExp);
    }

    @Test
    void logout_withNullTokens_doesNothing() {
        authService.logout(null, null);
        verifyNoInteractions(blacklistService);
    }

    @Test
    void logout_withBlankRefreshToken_doesNotBlacklistRefresh() {
        authService.logout("   ", null);
        verify(blacklistService, never()).blacklist(anyString(), any());
    }

    @Test
    void logout_withInvalidRefreshToken_doesNotBlacklistRefresh() {
        when(jwtUtil.validateRefreshToken("invalid")).thenReturn(false);

        authService.logout("invalid", null);

        verify(blacklistService, never()).blacklist(eq("invalid"), any());
    }

    @Test
    void logout_withNullAccessToken_onlyBlacklistsRefresh() {
        Instant refreshExp = Instant.now().plusSeconds(86400);
        when(jwtUtil.validateRefreshToken(REFRESH_TOKEN)).thenReturn(true);
        when(jwtUtil.extractExpirationFromRefreshToken(REFRESH_TOKEN)).thenReturn(refreshExp);

        authService.logout(REFRESH_TOKEN, null);

        verify(blacklistService).blacklist(REFRESH_TOKEN, refreshExp);
        verify(blacklistService, times(1)).blacklist(anyString(), any());
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private UserDetails userDetailsFor(String email) {
        return User.withUsername(email).password("pass").authorities(List.of()).build();
    }

    private UserEntity userEntity(String email, boolean mustSetPassword) {
        return UserEntity.builder()
                .username("testuser")
                .email(email)
                .password("encoded")
                .mustSetPassword(mustSetPassword)
                .build();
    }
}
