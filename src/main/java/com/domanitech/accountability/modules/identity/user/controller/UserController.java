package com.domanitech.accountability.modules.identity.user.controller;

import com.domanitech.accountability.modules.identity.user.request.UserRequest;
import com.domanitech.accountability.modules.identity.user.response.UserNameResponse;
import com.domanitech.accountability.modules.identity.user.response.UserResponse;
import com.domanitech.accountability.modules.identity.user.service.UserService;
import jakarta.validation.Valid;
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
 * Controller responsável pelos endpoints administrativos de gerenciamento de usuários,
 * expondo operações de criação, consulta, atualização e remoção protegidas por permissões granulares.
 */
@Tag(name = "Usuários", description = "Gerenciamento administrativo de usuários: criação, consulta, atualização e remoção")
@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService service;

    /**
     * Cria um novo usuário no sistema.
     * Requer a permissão {@code IDENTITY:USER:CREATE}.
     *
     * @param request dados do novo usuário (username, e-mail e senha)
     * @return {@link UserResponse} com os dados do usuário criado, com status HTTP 201
     */
    @Operation(summary = "Criar usuário", description = "Cria um novo usuário no sistema")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Usuário criado com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "409", description = "E-mail já cadastrado")
    })
    @PreAuthorize("hasAuthority('IDENTITY:USER:CREATE')")
    @PostMapping
    public ResponseEntity<UserResponse> create(@RequestBody @Valid UserRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createUser(request));
    }

    /**
     * Busca um usuário pelo ID.
     * Requer a permissão {@code IDENTITY:USER:READ}.
     *
     * @param id UUID do usuário
     * @return {@link UserResponse} com os dados do usuário encontrado
     */
    @Operation(summary = "Buscar usuário por ID", description = "Retorna os dados de um usuário pelo seu identificador")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Usuário encontrado"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Usuário não encontrado")
    })
    @PreAuthorize("hasAuthority('IDENTITY:USER:READ')")
    @GetMapping("/{id}")
    public ResponseEntity<UserResponse> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(service.findById(id));
    }

    /**
     * Lista todos os usuários cadastrados no sistema.
     * Requer a permissão {@code IDENTITY:USER:READ}.
     *
     * @return lista de {@link UserResponse} com todos os usuários
     */
    @Operation(summary = "Listar todos os usuários", description = "Retorna a lista completa de usuários cadastrados")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Lista retornada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    @PreAuthorize("hasAuthority('IDENTITY:USER:READ')")
    @GetMapping
    public ResponseEntity<List<UserResponse>> findAll() {
        return ResponseEntity.ok(service.findAll());
    }

    /**
     * Retorna a lista simplificada de todos os usuários com ID e nome, acessível a qualquer usuário autenticado.
     *
     * @return lista de {@link UserNameResponse} com ID e username de todos os usuários
     */
    @Operation(summary = "Listar nomes de usuários", description = "Retorna ID e nome de todos os usuários para uso em seletores")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Lista retornada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado")
    })
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/names")
    public ResponseEntity<List<UserNameResponse>> findAllNames() {
        return ResponseEntity.ok(service.findAllNames());
    }

    /**
     * Atualiza os dados de um usuário existente.
     * Requer a permissão {@code IDENTITY:USER:UPDATE}.
     *
     * @param id      UUID do usuário a ser atualizado
     * @param request novos dados do usuário
     * @return {@link UserResponse} com os dados atualizados
     */
    @Operation(summary = "Atualizar usuário", description = "Atualiza os dados de um usuário existente")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Usuário atualizado com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Usuário não encontrado")
    })
    @PreAuthorize("hasAuthority('IDENTITY:USER:UPDATE')")
    @PutMapping("/{id}")
    public ResponseEntity<UserResponse> update(
            @PathVariable UUID id,
            @RequestBody @Valid UserRequest request) {
        return ResponseEntity.ok(service.updateUser(id, request));
    }

    /**
     * Remove um usuário do sistema pelo ID.
     * Requer a permissão {@code IDENTITY:USER:DELETE}.
     *
     * @param id UUID do usuário a ser removido
     * @return resposta vazia com status HTTP 204
     */
    @Operation(summary = "Remover usuário", description = "Remove permanentemente um usuário do sistema")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Usuário removido com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Usuário não encontrado")
    })
    @PreAuthorize("hasAuthority('IDENTITY:USER:DELETE')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        service.deleteUser(id);
        return ResponseEntity.noContent().build();
    }
}
