package com.domanitech.accountability.modules.identity.permission.controller;

import com.domanitech.accountability.modules.identity.permission.request.CreatePermissionRequest;
import com.domanitech.accountability.modules.identity.permission.response.PermissionResponse;
import com.domanitech.accountability.modules.identity.permission.service.PermissionService;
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
 * Controller responsável pelos endpoints de gerenciamento de permissões granulares,
 * expondo operações de criação, consulta e remoção protegidas por permissões específicas.
 */
@Tag(name = "Permissões", description = "Gerenciamento de permissões granulares: criação, consulta e remoção")
@RestController
@RequestMapping("/permissions")
@RequiredArgsConstructor
public class PermissionController {

    private final PermissionService service;

    /**
     * Cria uma nova permissão no sistema.
     * Requer a permissão {@code IDENTITY:PERMISSION:CREATE}.
     *
     * @param request dados da nova permissão (módulo, recurso e ação)
     * @return {@link PermissionResponse} com os dados da permissão criada, com status HTTP 201
     */
    @Operation(summary = "Criar permissão", description = "Cria uma nova permissão granular no sistema")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Permissão criada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "409", description = "Permissão já existente")
    })
    @PreAuthorize("hasAuthority('IDENTITY:PERMISSION:CREATE')")
    @PostMapping
    public ResponseEntity<PermissionResponse> create(@RequestBody CreatePermissionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    /**
     * Lista todas as permissões cadastradas no sistema.
     * Requer a permissão {@code IDENTITY:PERMISSION:READ}.
     *
     * @return lista de {@link PermissionResponse} com todas as permissões
     */
    @Operation(summary = "Listar permissões", description = "Retorna todas as permissões cadastradas no sistema")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Lista retornada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    @PreAuthorize("hasAuthority('IDENTITY:PERMISSION:READ')")
    @GetMapping
    public ResponseEntity<List<PermissionResponse>> findAll() {
        return ResponseEntity.ok(service.findAll());
    }

    /**
     * Busca uma permissão pelo ID.
     * Requer a permissão {@code IDENTITY:PERMISSION:READ}.
     *
     * @param id UUID da permissão
     * @return {@link PermissionResponse} com os dados da permissão encontrada
     */
    @Operation(summary = "Buscar permissão por ID", description = "Retorna os dados de uma permissão pelo identificador")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Permissão encontrada"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Permissão não encontrada")
    })
    @PreAuthorize("hasAuthority('IDENTITY:PERMISSION:READ')")
    @GetMapping("/{id}")
    public ResponseEntity<PermissionResponse> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(service.findById(id));
    }

    /**
     * Remove uma permissão do sistema pelo ID.
     * Requer a permissão {@code IDENTITY:PERMISSION:DELETE}.
     *
     * @param id UUID da permissão a ser removida
     * @return resposta vazia com status HTTP 204
     */
    @Operation(summary = "Remover permissão", description = "Remove uma permissão do sistema pelo identificador")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Permissão removida com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Permissão não encontrada")
    })
    @PreAuthorize("hasAuthority('IDENTITY:PERMISSION:DELETE')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
