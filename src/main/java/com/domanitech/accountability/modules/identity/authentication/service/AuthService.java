package com.domanitech.accountability.modules.identity.authentication.service;

import com.domanitech.accountability.modules.identity.authentication.request.LoginRequest;
import com.domanitech.accountability.modules.identity.authentication.request.RefreshTokenRequest;
import com.domanitech.accountability.modules.identity.authentication.request.SetPasswordRequest;
import com.domanitech.accountability.modules.identity.authentication.response.LoginResponse;
import com.domanitech.accountability.modules.identity.authentication.security.JwtUtil;
import com.domanitech.accountability.modules.identity.user.entity.UserEntity;
import com.domanitech.accountability.modules.identity.user.repository.UserRepository;
import com.domanitech.accountability.shared.exception.http.ConflictException;
import com.domanitech.accountability.shared.exception.http.ForbiddenException;
import com.domanitech.accountability.shared.exception.http.NotFoundException;
import com.domanitech.accountability.shared.exception.http.ConflictException.UnauthorizedException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Serviço responsável pela autenticação de usuários, incluindo login, configuração de senha,
 * renovação de tokens JWT e encerramento de sessão (logout).
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenBlacklistService blacklistService;

    /**
     * Autentica um usuário com e-mail e senha e retorna um par de tokens JWT (access e refresh).
     *
     * @param req objeto contendo e-mail e senha do usuário
     * @return {@link LoginResponse} com o access token e o refresh token gerados
     * @throws NotFoundException   se o usuário não for encontrado no banco de dados após autenticação
     * @throws ForbiddenException  se o usuário ainda não tiver definido sua senha inicial
     */
    public LoginResponse authenticateUser(LoginRequest req) {

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(req.email(), req.password())
        );

        UserDetails userDetails = (UserDetails) authentication.getPrincipal();

        UserEntity user = userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new NotFoundException("Usuário não encontrado"));

        if (user.isMustSetPassword()) {
            throw new ForbiddenException(
                    "Você ainda não definiu sua senha. Verifique seu e-mail e acesse o link de configuração de senha."
            );
        }

        return buildTokens(userDetails.getUsername());
    }

    /**
     * Configura a senha inicial de um usuário a partir de um token de setup enviado por e-mail.
     * Após a configuração, o token é invalidado e o usuário recebe um par de tokens JWT.
     *
     * @param req objeto contendo o token de setup e a nova senha desejada
     * @return {@link LoginResponse} com os tokens JWT gerados após a configuração bem-sucedida
     * @throws NotFoundException se o token de setup não corresponder a nenhum usuário
     * @throws ConflictException se a senha já tiver sido configurada ou se o link tiver expirado
     */
    @Transactional
    public LoginResponse setupPassword(SetPasswordRequest req) {

        UserEntity user = userRepository.findBySetupToken(req.token())
                .orElseThrow(() -> new NotFoundException("Token inválido ou expirado"));

        if (!user.isMustSetPassword()) {
            throw new ConflictException("A senha já foi configurada para esta conta.");
        }

        if (user.getSetupTokenExpiresAt() != null && Instant.now().isAfter(user.getSetupTokenExpiresAt())) {
            throw new ConflictException("O link de configuração expirou. Solicite um novo acesso.");
        }

        user.setPassword(passwordEncoder.encode(req.newPassword()));
        user.setMustSetPassword(false);
        user.setSetupToken(null);
        user.setSetupTokenExpiresAt(null);
        userRepository.save(user);

        return buildTokens(user.getEmail());
    }

    /**
     * Renova o access token a partir de um refresh token válido e não revogado.
     *
     * @param request objeto contendo o refresh token a ser validado
     * @return {@link LoginResponse} com o novo access token e o mesmo refresh token
     * @throws ConflictException        se o refresh token for inválido ou estiver expirado
     * @throws UnauthorizedException    se o refresh token já tiver sido revogado (blacklist)
     */
    public LoginResponse refreshToken(RefreshTokenRequest request) {

        String refreshToken = request.refreshToken();

        if (!jwtUtil.validateRefreshToken(refreshToken)) {
            throw new ConflictException("Refresh token inválido ou expirado");
        }

        if (blacklistService.isBlacklisted(refreshToken)) {
            throw new UnauthorizedException("Sessão encerrada. Faça login novamente.");
        }

        String email = jwtUtil.extractEmailFromRefreshToken(refreshToken);
        String newAccessToken = jwtUtil.generateAccessToken(email);

        return new LoginResponse(newAccessToken, refreshToken);
    }

    /**
     * Encerra a sessão do usuário adicionando o refresh token e o access token à blacklist,
     * impedindo seu reuso futuro até a expiração natural de cada um.
     *
     * @param refreshToken o refresh token a ser revogado (pode ser {@code null} ou em branco)
     * @param accessToken  o access token a ser revogado (pode ser {@code null} ou em branco)
     */
    public void logout(String refreshToken, String accessToken) {
        if (refreshToken != null && !refreshToken.isBlank() && jwtUtil.validateRefreshToken(refreshToken)) {
            Instant expiresAt = jwtUtil.extractExpirationFromRefreshToken(refreshToken);
            blacklistService.blacklist(refreshToken, expiresAt);
        }

        if (accessToken != null && !accessToken.isBlank() && jwtUtil.validateAccessToken(accessToken)) {
            Instant expiresAt = jwtUtil.extractExpirationFromAccessToken(accessToken);
            blacklistService.blacklist(accessToken, expiresAt);
        }
    }

    private LoginResponse buildTokens(String email) {
        return new LoginResponse(
                jwtUtil.generateAccessToken(email),
                jwtUtil.generateRefreshToken(email)
        );
    }
}
