package com.domanitech.accountability.modules.expense.item.controller;

import com.domanitech.accountability.modules.expense.item.request.CreateExpenseRequest;
import com.domanitech.accountability.modules.expense.item.request.UpdateExpenseRequest;
import com.domanitech.accountability.modules.expense.item.response.ExpenseResponse;
import com.domanitech.accountability.modules.expense.item.service.ExpenseService;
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
 * Controller REST responsável pelos endpoints de gerenciamento de itens de despesa.
 * Expõe operações de CRUD sob o caminho {@code /expenses}, protegidas por autoridades específicas.
 */
@Tag(name = "Despesas", description = "Gerenciamento de itens de despesa: criação, consulta, atualização e exclusão")
@RestController
@RequestMapping("/expenses")
@RequiredArgsConstructor
public class ExpenseController {

    private final ExpenseService service;

    /**
     * Cria um novo item de despesa.
     * Requer a autoridade {@code EXPENSE:ITEM:CREATE}.
     *
     * @param req dados válidos para criação da despesa
     * @return despesa criada com status HTTP 201
     */
    @Operation(summary = "Criar despesa", description = "Cria um novo item de despesa")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Despesa criada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    @PostMapping
    @PreAuthorize("hasAuthority('EXPENSE:ITEM:CREATE')")
    public ResponseEntity<ExpenseResponse> create(
            @Valid @RequestBody CreateExpenseRequest req
            ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(service.create(req));
    }

    /**
     * Retorna todos os itens de despesa cadastrados.
     * Requer a autoridade {@code EXPENSE:ITEM:READ}.
     *
     * @return lista de despesas com status HTTP 200
     */
    @Operation(summary = "Listar despesas", description = "Retorna todos os itens de despesa cadastrados")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Lista retornada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    @GetMapping
    @PreAuthorize("hasAuthority('EXPENSE:ITEM:READ')")
    public ResponseEntity<List<ExpenseResponse>> getAll() {
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(service.findAll());
    }

    /**
     * Retorna um item de despesa específico pelo seu identificador.
     * Requer a autoridade {@code EXPENSE:ITEM:READ}.
     *
     * @param id identificador único da despesa
     * @return despesa encontrada com status HTTP 200
     */
    @Operation(summary = "Buscar despesa por ID", description = "Retorna um item de despesa pelo identificador")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Despesa encontrada"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Despesa não encontrada")
    })
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('EXPENSE:ITEM:READ')")
    public ResponseEntity<ExpenseResponse> getById(
            @PathVariable UUID id
            ) {
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(service.findById(id));
    }

    /**
     * Atualiza os dados de um item de despesa existente.
     * Requer a autoridade {@code EXPENSE:ITEM:UPDATE}.
     *
     * @param id      identificador único da despesa
     * @param request dados válidos para atualização
     * @return despesa atualizada com status HTTP 200
     */
    @Operation(summary = "Atualizar despesa", description = "Atualiza os dados de um item de despesa existente")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Despesa atualizada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Despesa não encontrada")
    })
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('EXPENSE:ITEM:UPDATE')")
    public ResponseEntity<ExpenseResponse> upload(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateExpenseRequest request
    ) {
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(service.update(id, request));
    }

    /**
     * Realiza a exclusão lógica de um item de despesa.
     * Requer a autoridade {@code EXPENSE:ITEM:DELETE}.
     *
     * @param id identificador único da despesa
     * @return resposta sem conteúdo com status HTTP 204
     */
    @Operation(summary = "Excluir despesa", description = "Realiza a exclusão lógica de um item de despesa")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Despesa excluída com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Despesa não encontrada")
    })
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('EXPENSE:ITEM:DELETE')")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
