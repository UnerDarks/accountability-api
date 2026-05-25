package com.domanitech.accountability.modules.accountabilities.documents.file.controller;

import com.domanitech.accountability.modules.accountabilities.documents.file.enums.AccountabilityDocumentType;
import com.domanitech.accountability.modules.accountabilities.documents.file.request.MarkMatchedRequest;
import com.domanitech.accountability.modules.accountabilities.documents.file.response.DocumentResponse;
import com.domanitech.accountability.modules.accountabilities.documents.file.service.AccountabilityDocumentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.List;
import java.util.UUID;

/**
 * Controller REST para gerenciamento de documentos físicos de uma accountability.
 * Expõe endpoints para upload, listagem, exclusão e vinculação de documentos a linhas
 * do relatório Excel, organizados por pasta.
 */
@Tag(name = "Documentos de Prestação de Contas", description = "Upload, listagem, exclusão e vinculação de documentos físicos de uma prestação de contas")
@RestController
@RequiredArgsConstructor
public class AccountabilityDocumentController {

    private final AccountabilityDocumentService service;

    /**
     * Realiza o upload de um documento para uma pasta de accountability.
     *
     * @param folderId identificador UUID da pasta de destino
     * @param file     arquivo enviado pelo cliente (multipart)
     * @param type     tipo do documento (NOTA_FISCAL, RECEIPT, BANK_STATEMENT, SUPPORTING_DOCUMENT)
     * @param user     usuário autenticado realizando o upload
     * @return documento salvo com status HTTP 201
     */
    @Operation(summary = "Upload de documento", description = "Faz upload de um documento para uma pasta de prestação de contas")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Documento enviado com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Pasta não encontrada")
    })
    @PreAuthorize("hasAuthority('ACCOUNTABILITY:DOCUMENT:UPLOAD')")
    @PostMapping("/accountabilities/folders/{folderId}/documents")
    public ResponseEntity<DocumentResponse> upload(
        @PathVariable UUID folderId,
        @RequestParam("file") MultipartFile file,
        @RequestParam("type") AccountabilityDocumentType type,
        @AuthenticationPrincipal UserDetails user
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(service.upload(folderId, file, type, user.getUsername()));
    }

    /**
     * Lista todos os documentos de uma pasta.
     *
     * @param folderId identificador UUID da pasta
     * @return lista de documentos contidos na pasta
     */
    @Operation(summary = "Listar documentos da pasta", description = "Retorna todos os documentos de uma pasta da prestação de contas")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Lista retornada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Pasta não encontrada")
    })
    @PreAuthorize("hasAuthority('ACCOUNTABILITY:DOCUMENT:READ')")
    @GetMapping("/accountabilities/folders/{folderId}/documents")
    public ResponseEntity<List<DocumentResponse>> getAll(
        @PathVariable UUID folderId
    ) {
        return ResponseEntity.ok(service.findByFolder(folderId));
    }

    /**
     * Remove um documento de uma pasta, excluindo também o arquivo do storage.
     *
     * @param folderId   identificador UUID da pasta que contém o documento
     * @param documentId identificador UUID do documento a ser excluído
     * @return resposta sem conteúdo com status HTTP 204
     */
    @Operation(summary = "Excluir documento", description = "Remove um documento da pasta e do armazenamento")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Documento removido com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Documento ou pasta não encontrado")
    })
    @PreAuthorize("hasAuthority('ACCOUNTABILITY:DOCUMENT:DELETE')")
    @DeleteMapping("/accountabilities/folders/{folderId}/documents/{documentId}")
    public ResponseEntity<Void> delete(
        @PathVariable UUID folderId,
        @PathVariable UUID documentId
    ) {
        service.delete(folderId, documentId);
        return ResponseEntity.noContent().build();
    }

    /**
     * Vincula manualmente um documento a uma linha do relatório Excel (conciliação manual).
     *
     * @param documentId identificador UUID do documento a ser vinculado
     * @param request    dados contendo o identificador da linha do relatório
     * @return resposta sem conteúdo com status HTTP 204
     */
    @Operation(summary = "Vincular documento à linha do relatório", description = "Vincula manualmente um documento a uma linha do relatório Excel")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Documento vinculado com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Documento ou linha não encontrado")
    })
    @PreAuthorize("hasAuthority('ACCOUNTABILITY:DOCUMENT:UPLOAD')")
    @PostMapping("/accountabilities/documents/{documentId}/mark-matched")
    public ResponseEntity<Void> markMatched(
        @PathVariable UUID documentId,
        @RequestBody @Valid MarkMatchedRequest request
    ) {
        service.markMatchedToReportLine(documentId, request.reportLineId());
        return ResponseEntity.noContent().build();
    }
}
