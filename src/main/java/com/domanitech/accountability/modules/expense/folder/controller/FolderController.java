package com.domanitech.accountability.modules.expense.folder.controller;

import com.domanitech.accountability.modules.expense.folder.request.CreateFolderRequest;
import com.domanitech.accountability.modules.expense.folder.request.UpdateFolderRequest;
import com.domanitech.accountability.modules.expense.folder.response.FolderResponse;
import com.domanitech.accountability.modules.expense.folder.service.FolderService;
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
 * Controller REST responsável pelos endpoints de gerenciamento de pastas de despesas.
 * Expõe operações de CRUD sob o caminho {@code /expenses/folders}, protegidas por autoridades específicas.
 */
@Tag(name = "Pastas de Despesas", description = "Gerenciamento de pastas para organização de despesas")
@RestController
@RequestMapping("/expenses/folders")
@RequiredArgsConstructor
public class FolderController {

    private final FolderService service;

    /**
     * Cria uma nova pasta vinculada a uma despesa.
     * Requer a autoridade {@code EXPENSE:FOLDER:CREATE}.
     *
     * @param req dados válidos para criação da pasta
     * @return pasta criada com status HTTP 201
     */
    @Operation(summary = "Criar pasta", description = "Cria uma nova pasta para organização de despesas")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Pasta criada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    @PreAuthorize("hasAuthority('EXPENSE:FOLDER:CREATE')")
    @PostMapping
    public ResponseEntity<FolderResponse> create(
            @Valid @RequestBody CreateFolderRequest req
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(service.create(req));
    }

    /**
     * Retorna todas as pastas cadastradas no sistema.
     * Requer a autoridade {@code EXPENSE:FOLDER:READ}.
     *
     * @return lista de todas as pastas com status HTTP 200
     */
    @Operation(summary = "Listar todas as pastas", description = "Retorna todas as pastas cadastradas no sistema")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Lista retornada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    @PreAuthorize("hasAuthority('EXPENSE:FOLDER:READ')")
    @GetMapping
    public ResponseEntity<List<FolderResponse>> getAll() {
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(service.findAll());
    }

    /**
     * Retorna todas as pastas vinculadas a uma despesa específica.
     * Requer a autoridade {@code EXPENSE:FOLDER:READ}.
     *
     * @param expenseId identificador da despesa
     * @return lista de pastas da despesa com status HTTP 200
     */
    @Operation(summary = "Listar pastas por despesa", description = "Retorna todas as pastas vinculadas a uma despesa específica")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Lista retornada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Despesa não encontrada")
    })
    @PreAuthorize("hasAuthority('EXPENSE:FOLDER:READ')")
    @GetMapping("/expense/{expenseId}")
    public ResponseEntity<List<FolderResponse>> getByExpense(
            @PathVariable UUID expenseId
    ) {
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(service.findByExpenseId(expenseId));
    }

    /**
     * Retorna uma pasta específica pelo seu identificador.
     * Requer a autoridade {@code EXPENSE:FOLDER:READ}.
     *
     * @param id identificador único da pasta
     * @return pasta encontrada com status HTTP 200
     */
    @Operation(summary = "Buscar pasta por ID", description = "Retorna uma pasta pelo identificador")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Pasta encontrada"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Pasta não encontrada")
    })
    @PreAuthorize("hasAuthority('EXPENSE:FOLDER:READ')")
    @GetMapping("/{id}")
    public ResponseEntity<FolderResponse> getById(
            @PathVariable UUID id
    ) {
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(service.findById(id));
    }

    /**
     * Atualiza os dados de uma pasta existente.
     * Requer a autoridade {@code EXPENSE:FOLDER:UPDATE}.
     *
     * @param id  identificador único da pasta
     * @param req dados válidos para atualização
     * @return pasta atualizada com status HTTP 200
     */
    @Operation(summary = "Atualizar pasta", description = "Atualiza os dados de uma pasta existente")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Pasta atualizada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Pasta não encontrada")
    })
    @PreAuthorize("hasAuthority('EXPENSE:FOLDER:UPDATE')")
    @PutMapping("/{id}")
    public ResponseEntity<FolderResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateFolderRequest req
    ) {
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(service.update(id, req));
    }

    /**
     * Realiza a exclusão lógica de uma pasta.
     * Requer a autoridade {@code EXPENSE:FOLDER:DELETE}.
     *
     * @param id identificador único da pasta
     * @return resposta sem conteúdo com status HTTP 204
     */
    @Operation(summary = "Excluir pasta", description = "Realiza a exclusão lógica de uma pasta")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Pasta excluída com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Pasta não encontrada")
    })
    @PreAuthorize("hasAuthority('EXPENSE:FOLDER:DELETE')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable UUID id
    ) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
