package com.domanitech.accountability.modules.project.controller;

import com.domanitech.accountability.modules.project.request.CreateProjectRequest;
import com.domanitech.accountability.modules.project.request.UpdateProjectRequest;
import com.domanitech.accountability.modules.project.response.ProjectResponse;
import com.domanitech.accountability.modules.project.service.ProjectService;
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
 * Controller REST responsável pelos endpoints de gerenciamento de projetos.
 * Expõe operações de CRUD sob o caminho {@code /projects}, protegidas por autoridades específicas.
 */
@Tag(name = "Projetos", description = "Gerenciamento de projetos: criação, consulta, atualização e exclusão")
@RestController
@RequestMapping("/projects")
@RequiredArgsConstructor
public class ProjectController {

    private final ProjectService service;

    /**
     * Cria um novo projeto.
     * Requer a autoridade {@code PROJECT:CORE:CREATE}.
     *
     * @param req dados válidos para criação do projeto
     * @return projeto criado com status HTTP 201
     */
    @Operation(summary = "Criar projeto", description = "Cria um novo projeto no sistema")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Projeto criado com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    @PreAuthorize("hasAuthority('PROJECT:CORE:CREATE')")
    @PostMapping
    public ResponseEntity<ProjectResponse> create(@Valid @RequestBody CreateProjectRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(req));
    }

    /**
     * Retorna todos os projetos cadastrados, ordenados do mais recente para o mais antigo.
     * Requer a autoridade {@code PROJECT:CORE:READ}.
     *
     * @return lista de projetos com status HTTP 200
     */
    @Operation(summary = "Listar todos os projetos", description = "Retorna todos os projetos ordenados do mais recente para o mais antigo")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Lista retornada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    @PreAuthorize("hasAuthority('PROJECT:CORE:READ')")
    @GetMapping
    public ResponseEntity<List<ProjectResponse>> listAll() {
        return ResponseEntity.ok(service.listAll());
    }

    /**
     * Retorna apenas os projetos com status ativo.
     * Requer a autoridade {@code PROJECT:CORE:READ}.
     *
     * @return lista de projetos ativos com status HTTP 200
     */
    @Operation(summary = "Listar projetos ativos", description = "Retorna apenas os projetos com status ativo")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Lista retornada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    @PreAuthorize("hasAuthority('PROJECT:CORE:READ')")
    @GetMapping("/active")
    public ResponseEntity<List<ProjectResponse>> listActive() {
        return ResponseEntity.ok(service.listActive());
    }

    /**
     * Retorna um projeto específico pelo seu identificador.
     * Requer a autoridade {@code PROJECT:CORE:READ}.
     *
     * @param id identificador único do projeto
     * @return projeto encontrado com status HTTP 200
     */
    @Operation(summary = "Buscar projeto por ID", description = "Retorna um projeto pelo identificador")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Projeto encontrado"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Projeto não encontrado")
    })
    @PreAuthorize("hasAuthority('PROJECT:CORE:READ')")
    @GetMapping("/{id}")
    public ResponseEntity<ProjectResponse> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(service.findById(id));
    }

    /**
     * Atualiza os dados de um projeto existente.
     * Requer a autoridade {@code PROJECT:CORE:UPDATE}.
     *
     * @param id  identificador único do projeto
     * @param req dados válidos para atualização
     * @return projeto atualizado com status HTTP 200
     */
    @Operation(summary = "Atualizar projeto", description = "Atualiza os dados de um projeto existente")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Projeto atualizado com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Projeto não encontrado")
    })
    @PreAuthorize("hasAuthority('PROJECT:CORE:UPDATE')")
    @PutMapping("/{id}")
    public ResponseEntity<ProjectResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateProjectRequest req) {
        return ResponseEntity.ok(service.update(id, req));
    }

    /**
     * Remove permanentemente um projeto do sistema.
     * Requer a autoridade {@code PROJECT:CORE:DELETE}.
     *
     * @param id identificador único do projeto
     * @return resposta sem conteúdo com status HTTP 204
     */
    @Operation(summary = "Excluir projeto", description = "Remove permanentemente um projeto do sistema")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Projeto removido com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Projeto não encontrado")
    })
    @PreAuthorize("hasAuthority('PROJECT:CORE:DELETE')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
