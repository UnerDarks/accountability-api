package com.domanitech.accountability.modules.identity.user.controller;

import com.domanitech.accountability.modules.identity.user.request.ChangePasswordRequest;
import com.domanitech.accountability.modules.identity.user.request.UpdateProfileRequest;
import com.domanitech.accountability.modules.identity.user.response.UserResponse;
import com.domanitech.accountability.modules.identity.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.web.bind.annotation.*;

/**
 * Controller responsável pelos endpoints de autogerenciamento do perfil do usuário autenticado,
 * permitindo consultar e atualizar o próprio perfil e alterar a senha.
 */
@Tag(name = "Perfil do Usuário", description = "Consulta e atualização do perfil do usuário autenticado e alteração de senha")
@RestController
@RequestMapping("/users/me")
@RequiredArgsConstructor
public class UserProfileController {

    private final UserService service;

    /**
     * Retorna os dados do perfil do usuário autenticado na sessão.
     * Requer a permissão {@code IDENTITY:PROFILE:READ}.
     *
     * @param principal detalhes do usuário autenticado injetado pelo Spring Security
     * @return {@link UserResponse} com os dados do perfil do usuário
     */
    @Operation(summary = "Meu perfil", description = "Retorna os dados do perfil do usuário autenticado")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Perfil retornado com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    @PreAuthorize("hasAuthority('IDENTITY:PROFILE:READ')")
    @GetMapping
    public ResponseEntity<UserResponse> getMe(@AuthenticationPrincipal UserDetails principal) {
        return ResponseEntity.ok(service.findByEmail(principal.getUsername()));
    }

    /**
     * Atualiza o perfil do usuário autenticado (username e telefone).
     * Requer a permissão {@code IDENTITY:PROFILE:UPDATE}.
     *
     * @param principal detalhes do usuário autenticado injetado pelo Spring Security
     * @param request   dados a serem atualizados no perfil
     * @return {@link UserResponse} com o perfil atualizado
     */
    @Operation(summary = "Atualizar meu perfil", description = "Atualiza os dados do perfil do usuário autenticado")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Perfil atualizado com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    @PreAuthorize("hasAuthority('IDENTITY:PROFILE:UPDATE')")
    @PutMapping
    public ResponseEntity<UserResponse> updateMe(
            @AuthenticationPrincipal UserDetails principal,
            @RequestBody @Valid UpdateProfileRequest request) {
        return ResponseEntity.ok(service.updateProfile(principal.getUsername(), request));
    }

    /**
     * Altera a senha do usuário autenticado após validar a senha atual.
     * Requer a permissão {@code IDENTITY:PROFILE:CHANGE_PASSWORD}.
     *
     * @param principal detalhes do usuário autenticado injetado pelo Spring Security
     * @param request   objeto contendo a senha atual e a nova senha desejada
     * @return resposta vazia com status HTTP 204
     */
    @Operation(summary = "Alterar senha", description = "Altera a senha do usuário autenticado após validar a senha atual")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Senha alterada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Senha atual incorreta ou não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    @PreAuthorize("hasAuthority('IDENTITY:PROFILE:CHANGE_PASSWORD')")
    @PostMapping("/change-password")
    public ResponseEntity<Void> changePassword(
            @AuthenticationPrincipal UserDetails principal,
            @RequestBody @Valid ChangePasswordRequest request) {
        service.changePassword(principal.getUsername(), request);
        return ResponseEntity.noContent().build();
    }
}
