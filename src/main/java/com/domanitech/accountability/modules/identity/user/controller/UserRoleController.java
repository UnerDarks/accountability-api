package com.domanitech.accountability.modules.identity.user.controller;

import com.domanitech.accountability.modules.identity.user.request.AssignRoleRequest;
import com.domanitech.accountability.modules.identity.user.response.UserRoleResponse;
import com.domanitech.accountability.modules.identity.user.service.UserRoleService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Controller responsável pelos endpoints de gerenciamento de roles de usuários,
 * permitindo atribuir, remover e listar as roles associadas a um usuário específico.
 */
@Tag(name = "Roles de Usuário", description = "Atribuição, remoção e listagem de roles associadas a um usuário")
@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserRoleController {

    private final UserRoleService service;

    /**
     * Atribui uma role a um usuário.
     * Requer a permissão {@code IDENTITY:USER_ROLE:ASSIGN}.
     *
     * @param userId  UUID do usuário que receberá a role
     * @param request objeto contendo o UUID da role a ser atribuída
     * @return resposta vazia com status HTTP 204
     */
    @Operation(summary = "Atribuir role a usuário", description = "Associa uma role a um usuário específico")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Role atribuída com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Usuário ou role não encontrado"),
        @ApiResponse(responseCode = "409", description = "Usuário já possui essa role")
    })
    @PreAuthorize("hasAuthority('IDENTITY:USER_ROLE:ASSIGN')")
    @PostMapping("/{userId}/roles")
    public ResponseEntity<Void> assignRole(
            @PathVariable UUID userId,
            @RequestBody AssignRoleRequest request
    ) {
        service.assignRole(userId, request.roleId());
        return ResponseEntity.noContent().build();
    }

    /**
     * Remove uma role de um usuário.
     * Requer a permissão {@code IDENTITY:USER_ROLE:REMOVE}.
     *
     * @param userId UUID do usuário que terá a role removida
     * @param roleId UUID da role a ser removida
     * @return resposta vazia com status HTTP 204
     */
    @Operation(summary = "Remover role de usuário", description = "Desassocia uma role de um usuário específico")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Role removida com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Usuário ou role não encontrado")
    })
    @PreAuthorize("hasAuthority('IDENTITY:USER_ROLE:REMOVE')")
    @DeleteMapping("/{userId}/roles/{roleId}")
    public ResponseEntity<Void> removeRole(
            @PathVariable UUID userId,
            @PathVariable UUID roleId
    ) {
        service.removeRole(userId, roleId);
        return ResponseEntity.noContent().build();
    }

    /**
     * Lista as roles atribuídas a um usuário.
     * Requer a permissão {@code IDENTITY:USER_ROLE:READ}.
     *
     * @param userId UUID do usuário
     * @return lista de {@link UserRoleResponse} com as roles do usuário
     */
    @Operation(summary = "Listar roles do usuário", description = "Retorna todas as roles atribuídas a um usuário")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Roles retornadas com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Usuário não encontrado")
    })
    @PreAuthorize("hasAuthority('IDENTITY:USER_ROLE:READ')")
    @GetMapping("/{userId}/roles")
    public ResponseEntity<List<UserRoleResponse>> getRoles(@PathVariable UUID userId) {
        return ResponseEntity.ok(service.getRoles(userId));
    }
}