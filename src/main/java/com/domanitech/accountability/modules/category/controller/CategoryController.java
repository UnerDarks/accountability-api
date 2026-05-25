package com.domanitech.accountability.modules.category.controller;

import com.domanitech.accountability.modules.category.request.CreateCategoryRequest;
import com.domanitech.accountability.modules.category.request.UpdateCategoryRequest;
import com.domanitech.accountability.modules.category.response.CategoryResponse;
import com.domanitech.accountability.modules.category.service.CategoryService;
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
 * Controller REST responsável pelos endpoints de gerenciamento de categorias de despesas.
 * Expõe operações de CRUD sob o caminho {@code /categories}, protegidas por autoridades específicas.
 */
@Tag(name = "Categorias", description = "Gerenciamento de categorias de despesas: criação, consulta, atualização e exclusão")
@RestController
@RequestMapping("/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService service;

    /**
     * Cria uma nova categoria.
     * Requer a autoridade {@code EXPENSE:CATEGORY:CREATE}.
     *
     * @param req dados válidos para criação da categoria
     * @return categoria criada com status HTTP 201
     */
    @Operation(summary = "Criar categoria", description = "Cria uma nova categoria de despesa")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Categoria criada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "409", description = "Categoria já existente")
    })
    @PreAuthorize("hasAuthority('EXPENSE:CATEGORY:CREATE')")
    @PostMapping
    public ResponseEntity<CategoryResponse> create(@Valid @RequestBody CreateCategoryRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(req));
    }

    /**
     * Retorna todas as categorias cadastradas.
     * Requer a autoridade {@code EXPENSE:CATEGORY:READ}.
     *
     * @return lista de categorias com status HTTP 200
     */
    @Operation(summary = "Listar categorias", description = "Retorna todas as categorias de despesas cadastradas")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Lista retornada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    @PreAuthorize("hasAuthority('EXPENSE:CATEGORY:READ')")
    @GetMapping
    public ResponseEntity<List<CategoryResponse>> getAll() {
        return ResponseEntity.ok(service.findAll());
    }

    /**
     * Retorna uma categoria específica pelo seu identificador.
     * Requer a autoridade {@code EXPENSE:CATEGORY:READ}.
     *
     * @param id identificador único da categoria
     * @return categoria encontrada com status HTTP 200
     */
    @Operation(summary = "Buscar categoria por ID", description = "Retorna uma categoria pelo identificador")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Categoria encontrada"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Categoria não encontrada")
    })
    @PreAuthorize("hasAuthority('EXPENSE:CATEGORY:READ')")
    @GetMapping("/{id}")
    public ResponseEntity<CategoryResponse> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(service.findById(id));
    }

    /**
     * Atualiza os dados de uma categoria existente.
     * Requer a autoridade {@code EXPENSE:CATEGORY:UPDATE}.
     *
     * @param id  identificador único da categoria
     * @param req dados válidos para atualização
     * @return categoria atualizada com status HTTP 200
     */
    @Operation(summary = "Atualizar categoria", description = "Atualiza os dados de uma categoria existente")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Categoria atualizada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Categoria não encontrada")
    })
    @PreAuthorize("hasAuthority('EXPENSE:CATEGORY:UPDATE')")
    @PutMapping("/{id}")
    public ResponseEntity<CategoryResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateCategoryRequest req
    ) {
        return ResponseEntity.ok(service.update(id, req));
    }

    /**
     * Realiza a exclusão lógica de uma categoria.
     * Requer a autoridade {@code EXPENSE:CATEGORY:DELETE}.
     *
     * @param id identificador único da categoria
     * @return resposta sem conteúdo com status HTTP 204
     */
    @Operation(summary = "Excluir categoria", description = "Realiza a exclusão lógica de uma categoria")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Categoria excluída com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Categoria não encontrada")
    })
    @PreAuthorize("hasAuthority('EXPENSE:CATEGORY:DELETE')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
