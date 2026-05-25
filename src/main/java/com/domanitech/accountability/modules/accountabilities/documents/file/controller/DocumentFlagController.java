package com.domanitech.accountability.modules.accountabilities.documents.file.controller;

import com.domanitech.accountability.modules.accountabilities.documents.file.request.AddDocumentFlagRequest;
import com.domanitech.accountability.modules.accountabilities.documents.file.request.ResolveDocumentFlagRequest;
import com.domanitech.accountability.modules.accountabilities.documents.file.response.DocumentFlagResponse;
import com.domanitech.accountability.modules.accountabilities.documents.file.service.DocumentFlagService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import java.util.List;
import java.util.UUID;

/**
 * Controller REST para gerenciamento de flags (sinalizações) em documentos de accountability.
 * Permite listar, criar, resolver, ignorar e excluir flags de um documento específico.
 */
@Tag(name = "Flags de Documentos", description = "Gerenciamento de sinalizações em documentos de prestação de contas: criação, resolução, ignorar e exclusão")
@RestController
@RequestMapping("/accountabilities/documents/{documentId}/flags")
@RequiredArgsConstructor
public class DocumentFlagController {

    private final DocumentFlagService service;

    /**
     * Retorna todas as flags de um documento em ordem cronológica.
     *
     * @param documentId identificador UUID do documento
     * @return lista de flags do documento
     */
    @Operation(summary = "Listar flags do documento", description = "Retorna todas as sinalizações de um documento em ordem cronológica")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Flags retornadas com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Documento não encontrado")
    })
    @PreAuthorize("hasAuthority('ACCOUNTABILITY:DOCUMENT_FLAG:READ')")
    @GetMapping
    public ResponseEntity<List<DocumentFlagResponse>> getAll(@PathVariable UUID documentId) {
        return ResponseEntity.ok(service.findByDocumentId(documentId));
    }

    /**
     * Adiciona uma nova flag a um documento.
     *
     * @param documentId identificador UUID do documento a ser sinalizado
     * @param request    dados da flag (tipo, severidade e nota)
     * @param user       usuário revisor autenticado
     * @return flag criada com status HTTP 201
     */
    @Operation(summary = "Adicionar flag ao documento", description = "Cria uma nova sinalização em um documento")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Flag criada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Documento não encontrado")
    })
    @PreAuthorize("hasAuthority('ACCOUNTABILITY:DOCUMENT_FLAG:CREATE')")
    @PostMapping
    public ResponseEntity<DocumentFlagResponse> add(
            @PathVariable UUID documentId,
            @RequestBody @Valid AddDocumentFlagRequest request,
            @AuthenticationPrincipal UserDetails user
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.add(documentId, request, user.getUsername()));
    }

    /**
     * Resolve uma flag de um documento, registrando o texto de resolução e o responsável.
     *
     * @param documentId identificador UUID do documento
     * @param flagId     identificador UUID da flag a ser resolvida
     * @param request    dados da resolução (texto explicativo)
     * @param user       usuário autenticado que está resolvendo a flag
     * @return flag atualizada com status {@code RESOLVED}
     */
    @Operation(summary = "Resolver flag", description = "Resolve uma sinalização do documento com texto de resolução")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Flag resolvida com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Flag ou documento não encontrado")
    })
    @PreAuthorize("hasAuthority('ACCOUNTABILITY:DOCUMENT_FLAG:RESOLVE')")
    @PatchMapping("/{flagId}/resolve")
    public ResponseEntity<DocumentFlagResponse> resolve(
            @PathVariable UUID documentId,
            @PathVariable UUID flagId,
            @RequestBody @Valid ResolveDocumentFlagRequest request,
            @AuthenticationPrincipal UserDetails user
    ) {
        return ResponseEntity.ok(service.resolve(documentId, flagId, request, user.getUsername()));
    }

    /**
     * Marca uma flag como ignorada, sem fornecer uma resolução formal.
     *
     * @param documentId identificador UUID do documento
     * @param flagId     identificador UUID da flag a ser ignorada
     * @param user       usuário autenticado responsável pela ação
     * @return flag atualizada com status {@code IGNORED}
     */
    @Operation(summary = "Ignorar flag", description = "Marca uma sinalização como ignorada sem resolução formal")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Flag ignorada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Flag ou documento não encontrado")
    })
    @PreAuthorize("hasAuthority('ACCOUNTABILITY:DOCUMENT_FLAG:IGNORE')")
    @PatchMapping("/{flagId}/ignore")
    public ResponseEntity<DocumentFlagResponse> ignore(
            @PathVariable UUID documentId,
            @PathVariable UUID flagId,
            @AuthenticationPrincipal UserDetails user
    ) {
        return ResponseEntity.ok(service.ignore(documentId, flagId, user.getUsername()));
    }

    /**
     * Remove permanentemente uma flag de um documento.
     *
     * @param documentId identificador UUID do documento
     * @param flagId     identificador UUID da flag a ser removida
     * @return resposta sem conteúdo com status HTTP 204
     */
    @Operation(summary = "Excluir flag", description = "Remove permanentemente uma sinalização de um documento")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Flag removida com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Flag ou documento não encontrado")
    })
    @PreAuthorize("hasAuthority('ACCOUNTABILITY:DOCUMENT_FLAG:DELETE')")
    @DeleteMapping("/{flagId}")
    public ResponseEntity<Void> delete(
            @PathVariable UUID documentId,
            @PathVariable UUID flagId
    ) {
        service.delete(documentId, flagId);
        return ResponseEntity.noContent().build();
    }
}
