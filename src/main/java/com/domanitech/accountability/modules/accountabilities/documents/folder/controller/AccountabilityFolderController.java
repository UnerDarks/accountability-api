package com.domanitech.accountability.modules.accountabilities.documents.folder.controller;

import com.domanitech.accountability.modules.accountabilities.documents.folder.request.CreateFolderRequest;
import com.domanitech.accountability.modules.accountabilities.documents.folder.response.FolderResponse;
import com.domanitech.accountability.modules.accountabilities.documents.folder.service.AccountabilityFolderService;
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
 * Controller REST para gerenciamento de pastas de documentos em uma accountability.
 * Permite criar pastas raiz e subpastas, listar pastas por nível e excluir pastas.
 */
@Tag(name = "Pastas de Documentos", description = "Gerenciamento de pastas de documentos em uma prestação de contas: criação, listagem e exclusão")
@RestController
@RequestMapping("/accountabilities/{accountabilityId}/folders")
@RequiredArgsConstructor
public class AccountabilityFolderController {

    private final AccountabilityFolderService service;

    /**
     * Cria uma nova pasta (raiz ou subpasta) para uma accountability.
     *
     * @param accountabilityId identificador UUID da accountability
     * @param req              dados da pasta a ser criada (nome e pasta pai opcional)
     * @return pasta criada com status HTTP 201
     */
    @Operation(summary = "Criar pasta de documentos", description = "Cria uma nova pasta raiz ou subpasta para organização de documentos")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Pasta criada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Prestação de contas não encontrada")
    })
    @PreAuthorize("hasAuthority('ACCOUNTABILITY:FOLDER:CREATE')")
    @PostMapping
    public ResponseEntity<FolderResponse> create(
        @PathVariable UUID accountabilityId,
        @Valid @RequestBody CreateFolderRequest req
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(accountabilityId, req));
    }

    /**
     * Retorna as pastas raiz de uma accountability.
     *
     * @param accountabilityId identificador UUID da accountability
     * @return lista de pastas raiz (sem pasta pai)
     */
    @Operation(summary = "Listar pastas raiz", description = "Retorna as pastas raiz da prestação de contas")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Pastas retornadas com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Prestação de contas não encontrada")
    })
    @PreAuthorize("hasAuthority('ACCOUNTABILITY:FOLDER:READ')")
    @GetMapping
    public ResponseEntity<List<FolderResponse>> getRootFolders(
        @PathVariable UUID accountabilityId
    ) {
        return ResponseEntity.ok(service.findRootFolders(accountabilityId));
    }

    /**
     * Retorna as subpastas diretas de uma pasta pai.
     *
     * @param accountabilityId identificador UUID da accountability (não utilizado diretamente, validado pela URL)
     * @param folderId         identificador UUID da pasta pai
     * @return lista de subpastas da pasta informada
     */
    @Operation(summary = "Listar subpastas", description = "Retorna as subpastas diretas de uma pasta pai")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Subpastas retornadas com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Pasta não encontrada")
    })
    @PreAuthorize("hasAuthority('ACCOUNTABILITY:FOLDER:READ')")
    @GetMapping("/{folderId}/subfolders")
    public ResponseEntity<List<FolderResponse>> getSubFolders(
        @PathVariable UUID accountabilityId,
        @PathVariable UUID folderId
    ) {
        return ResponseEntity.ok(service.findSubFolders(folderId));
    }

    /**
     * Remove uma pasta de uma accountability.
     *
     * @param accountabilityId identificador UUID da accountability
     * @param folderId         identificador UUID da pasta a ser removida
     * @return resposta sem conteúdo com status HTTP 204
     */
    @Operation(summary = "Excluir pasta de documentos", description = "Remove uma pasta de documentos da prestação de contas")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Pasta removida com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Pasta não encontrada")
    })
    @PreAuthorize("hasAuthority('ACCOUNTABILITY:FOLDER:DELETE')")
    @DeleteMapping("/{folderId}")
    public ResponseEntity<Void> delete(
        @PathVariable UUID accountabilityId,
        @PathVariable UUID folderId
    ) {
        service.delete(folderId);
        return ResponseEntity.noContent().build();
    }
}
