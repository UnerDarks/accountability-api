package com.domanitech.accountability.modules.identity.role.controller;

import com.domanitech.accountability.modules.identity.permission.response.PermissionResponse;
import com.domanitech.accountability.modules.identity.role.service.RolePermissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import java.util.List;
import java.util.UUID;

/**
 * Controller responsável pelos endpoints de gerenciamento de permissões de roles,
 * permitindo atribuir, remover e listar as permissões vinculadas a uma role específica.
 */
@Tag(name = "Permissões de Roles", description = "Atribuição, remoção e listagem de permissões vinculadas a uma role")
@RestController
@RequestMapping("/roles")
@RequiredArgsConstructor
public class RolePermissionController {

    private final RolePermissionService service;

    /**
     * Atribui uma permissão a uma role.
     * Requer a permissão {@code IDENTITY:ROLE_PERMISSION:ASSIGN}.
     *
     * @param roleId       UUID da role que receberá a permissão
     * @param permissionId UUID da permissão a ser atribuída
     * @return resposta vazia com status HTTP 204
     */
    @Operation(summary = "Atribuir permissão a role", description = "Vincula uma permissão a uma role específica")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Permissão atribuída com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Role ou permissão não encontrada"),
        @ApiResponse(responseCode = "409", description = "Role já possui essa permissão")
    })
    @PreAuthorize("hasAuthority('IDENTITY:ROLE_PERMISSION:ASSIGN')")
    @PostMapping("/{roleId}/permissions/{permissionId}")
    public ResponseEntity<Void> assignPermission(
            @PathVariable UUID roleId,
            @PathVariable UUID permissionId
    ) {
        service.assignPermission(roleId, permissionId);
        return ResponseEntity.noContent().build();
    }

    /**
     * Remove uma permissão de uma role.
     * Requer a permissão {@code IDENTITY:ROLE_PERMISSION:REMOVE}.
     *
     * @param roleId       UUID da role que terá a permissão removida
     * @param permissionId UUID da permissão a ser removida
     * @return resposta vazia com status HTTP 204
     */
    @Operation(summary = "Remover permissão de role", description = "Desvincula uma permissão de uma role específica")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Permissão removida com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Role ou permissão não encontrada")
    })
    @PreAuthorize("hasAuthority('IDENTITY:ROLE_PERMISSION:REMOVE')")
    @DeleteMapping("/{roleId}/permissions/{permissionId}")
    public ResponseEntity<Void> removePermission(
            @PathVariable UUID roleId,
            @PathVariable UUID permissionId
    ) {
        service.removePermission(roleId, permissionId);
        return ResponseEntity.noContent().build();
    }

    /**
     * Lista as permissões atribuídas a uma role.
     * Requer a permissão {@code IDENTITY:ROLE_PERMISSION:READ}.
     *
     * @param roleId UUID da role
     * @return lista de {@link PermissionResponse} com as permissões da role
     */
    @Operation(summary = "Listar permissões da role", description = "Retorna todas as permissões vinculadas a uma role")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Permissões retornadas com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Role não encontrada")
    })
    @PreAuthorize("hasAuthority('IDENTITY:ROLE_PERMISSION:READ')")
    @GetMapping("/{roleId}/permissions")
    public ResponseEntity<List<PermissionResponse>> getPermissions(@PathVariable UUID roleId) {
        return ResponseEntity.ok(service.getPermissionsByRole(roleId));
    }
}
