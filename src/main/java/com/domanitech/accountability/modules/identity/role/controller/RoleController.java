package com.domanitech.accountability.modules.identity.role.controller;

import com.domanitech.accountability.modules.identity.role.request.CreateRoleRequest;
import com.domanitech.accountability.modules.identity.role.response.RoleResponse;
import com.domanitech.accountability.modules.identity.role.service.RoleService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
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
 * Controller responsável pelos endpoints de gerenciamento de roles do sistema,
 * expondo operações de CRUD protegidas por permissões granulares.
 */
@Tag(name = "Roles", description = "Gerenciamento de roles do sistema: criação, consulta, atualização e remoção")
@RestController
@RequestMapping("/roles")
@RequiredArgsConstructor
public class RoleController {

    private final RoleService service;

    /**
     * Cria uma nova role no sistema.
     * Requer a permissão {@code IDENTITY:ROLE:CREATE}.
     *
     * @param request dados da nova role (nome e descrição)
     * @return {@link RoleResponse} com os dados da role criada, com status HTTP 201
     */
    @Operation(summary = "Criar role", description = "Cria uma nova role no sistema")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Role criada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "409", description = "Role já existente")
    })
    @PreAuthorize("hasAuthority('IDENTITY:ROLE:CREATE')")
    @PostMapping
    public ResponseEntity<RoleResponse> create(@RequestBody CreateRoleRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    /**
     * Lista todas as roles cadastradas no sistema.
     * Requer a permissão {@code IDENTITY:ROLE:READ}.
     *
     * @return lista de {@link RoleResponse} com todas as roles
     */
    @Operation(summary = "Listar roles", description = "Retorna todas as roles cadastradas no sistema")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Lista retornada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    @PreAuthorize("hasAuthority('IDENTITY:ROLE:READ')")
    @GetMapping
    public ResponseEntity<List<RoleResponse>> findAll() {
        return ResponseEntity.ok(service.findAll());
    }

    /**
     * Busca uma role pelo ID.
     * Requer a permissão {@code IDENTITY:ROLE:READ}.
     *
     * @param id UUID da role
     * @return {@link RoleResponse} com os dados da role encontrada
     */
    @Operation(summary = "Buscar role por ID", description = "Retorna os dados de uma role pelo identificador")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Role encontrada"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Role não encontrada")
    })
    @PreAuthorize("hasAuthority('IDENTITY:ROLE:READ')")
    @GetMapping("/{id}")
    public ResponseEntity<RoleResponse> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(service.findByIdAsResponse(id));
    }

    /**
     * Atualiza os dados de uma role existente.
     * Requer a permissão {@code IDENTITY:ROLE:UPDATE}.
     *
     * @param id      UUID da role a ser atualizada
     * @param request novos dados da role (nome e descrição)
     * @return {@link RoleResponse} com os dados atualizados
     */
    @Operation(summary = "Atualizar role", description = "Atualiza os dados de uma role existente")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Role atualizada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Role não encontrada")
    })
    @PreAuthorize("hasAuthority('IDENTITY:ROLE:UPDATE')")
    @PutMapping("/{id}")
    public ResponseEntity<RoleResponse> update(
            @PathVariable UUID id,
            @RequestBody CreateRoleRequest request
    ) {
        return ResponseEntity.ok(service.update(id, request));
    }

    /**
     * Remove uma role do sistema pelo ID.
     * Requer a permissão {@code IDENTITY:ROLE:DELETE}.
     *
     * @param id UUID da role a ser removida
     * @return resposta vazia com status HTTP 204
     */
    @Operation(summary = "Remover role", description = "Remove uma role do sistema pelo identificador")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Role removida com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Role não encontrada")
    })
    @PreAuthorize("hasAuthority('IDENTITY:ROLE:DELETE')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
