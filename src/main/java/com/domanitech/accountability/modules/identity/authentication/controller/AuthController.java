package com.domanitech.accountability.modules.identity.authentication.controller;

import com.domanitech.accountability.modules.identity.authentication.request.LoginRequest;
import com.domanitech.accountability.modules.identity.authentication.request.RefreshTokenRequest;
import com.domanitech.accountability.modules.identity.authentication.request.SetPasswordRequest;
import com.domanitech.accountability.modules.identity.authentication.response.LoginResponse;
import com.domanitech.accountability.modules.identity.authentication.service.AuthService;
import com.domanitech.accountability.modules.identity.user.request.UserRequest;
import com.domanitech.accountability.modules.identity.user.response.UserResponse;
import com.domanitech.accountability.modules.identity.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.User;
import org.springframework.web.bind.annotation.*;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;

/**
 * Controller responsável pelos endpoints públicos e semi-protegidos de autenticação,
 * incluindo login, cadastro, renovação de token, configuração de senha e logout.
 */
@Tag(name = "Autenticação", description = "Login, cadastro, renovação de token, configuração de senha e logout")
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService service;
    private final UserService userService;

    /**
     * Autentica um usuário com e-mail e senha e retorna um par de tokens JWT.
     *
     * @param request credenciais de login (e-mail e senha)
     * @return {@link LoginResponse} contendo access token e refresh token
     */
    @Operation(summary = "Login", description = "Autentica com e-mail e senha e retorna par de tokens JWT", security = {})
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Login realizado com sucesso"),
        @ApiResponse(responseCode = "401", description = "Credenciais inválidas")
    })
    @PostMapping("/sign-in")
    public ResponseEntity<LoginResponse> signIn(
            @RequestBody @Valid LoginRequest request
    ) {
        return ResponseEntity.ok(service.authenticateUser(request));
    }

    /**
     * Cadastra um novo usuário no sistema com a role padrão {@code USER}.
     *
     * @param request dados do novo usuário (nome, e-mail e senha)
     * @return {@link UserResponse} com os dados do usuário criado, com status HTTP 201
     */
    @Operation(summary = "Cadastro de usuário", description = "Registra um novo usuário com a role padrão USER", security = {})
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Usuário cadastrado com sucesso"),
        @ApiResponse(responseCode = "409", description = "E-mail já cadastrado")
    })
    @PostMapping("/sign-up")
    public ResponseEntity<UserResponse> signUp(
            @RequestBody @Valid UserRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.createUser(request));
    }

    /**
     * Renova o access token a partir de um refresh token válido.
     *
     * @param request objeto contendo o refresh token
     * @return {@link LoginResponse} com o novo access token e o mesmo refresh token
     */
    @Operation(summary = "Renovar token", description = "Renova o access token a partir de um refresh token válido", security = {})
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Token renovado com sucesso"),
        @ApiResponse(responseCode = "401", description = "Refresh token inválido ou expirado")
    })
    @PostMapping("/refresh")
    public ResponseEntity<LoginResponse> refresh(
            @RequestBody @Valid RefreshTokenRequest request
    ) {
        return ResponseEntity.ok(service.refreshToken(request));
    }

    /**
     * Configura a senha inicial de um usuário a partir do token de setup enviado por e-mail.
     *
     * @param request objeto contendo o token de setup e a nova senha
     * @return {@link LoginResponse} com os tokens JWT gerados após a configuração
     */
    @Operation(summary = "Configurar senha inicial", description = "Define a senha do usuário a partir do token de setup enviado por e-mail", security = {})
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Senha configurada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Token de setup inválido ou expirado")
    })
    @PostMapping("/setup-password")
    public ResponseEntity<LoginResponse> setupPassword(
            @RequestBody @Valid SetPasswordRequest request
    ) {
        return ResponseEntity.ok(service.setupPassword(request));
    }

    /**
     * Encerra a sessão do usuário autenticado revogando o refresh token e o access token.
     * Requer a permissão {@code AUTH:SESSION:LOGOUT}.
     *
     * @param request    objeto contendo o refresh token a ser revogado
     * @param authHeader cabeçalho {@code Authorization} contendo o access token Bearer
     * @return resposta vazia com status HTTP 204
     */
    @Operation(summary = "Logout", description = "Revoga o refresh token e o access token, encerrando a sessão")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Logout realizado com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado")
    })
    @PreAuthorize("hasAuthority('AUTH:SESSION:LOGOUT')")
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @RequestBody RefreshTokenRequest request,
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        String accessToken = (authHeader != null && authHeader.startsWith("Bearer "))
                ? authHeader.substring(7) : null;
        service.logout(request.refreshToken(), accessToken);
        return ResponseEntity.noContent().build();
    }

    /**
     * Retorna o e-mail do usuário autenticado na sessão atual.
     * Requer a permissão {@code AUTH:PROFILE:READ}.
     *
     * @param user principal do Spring Security injetado automaticamente
     * @return e-mail do usuário autenticado
     */
    @Operation(summary = "Usuário atual", description = "Retorna o e-mail do usuário autenticado na sessão")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "E-mail retornado com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    @PreAuthorize("hasAuthority('AUTH:PROFILE:READ')")
    @GetMapping("/me")
    public ResponseEntity<?> getCurrentUser(
            @AuthenticationPrincipal User user
    ) {
        return ResponseEntity.ok(user.getUsername());
    }
}