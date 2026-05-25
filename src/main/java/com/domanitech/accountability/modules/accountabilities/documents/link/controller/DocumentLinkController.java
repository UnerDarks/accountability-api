package com.domanitech.accountability.modules.accountabilities.documents.link.controller;

import com.domanitech.accountability.modules.accountabilities.documents.link.request.DocumentLinkRequest;
import com.domanitech.accountability.modules.accountabilities.documents.link.response.DocumentLinkResponse;
import com.domanitech.accountability.modules.accountabilities.documents.link.service.DocumentLinkService;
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
 * Controller REST para gerenciamento de vínculos entre notas fiscais e comprovantes
 * de pagamento de uma accountability, permitindo criar e desfazer associações manualmente.
 */
@Tag(name = "Vínculos de Documentos", description = "Gerenciamento de vínculos entre notas fiscais e comprovantes de pagamento")
@RestController
@RequestMapping("/accountabilities/{accountabilityId}/document-links")
@RequiredArgsConstructor
public class DocumentLinkController {

    private final DocumentLinkService service;

    /**
     * Retorna todos os vínculos NF ↔ Comprovante de uma accountability.
     *
     * @param accountabilityId identificador UUID da accountability
     * @return lista de vínculos existentes
     */
    @Operation(summary = "Listar vínculos de documentos", description = "Retorna todos os vínculos entre notas fiscais e comprovantes de uma prestação de contas")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Vínculos retornados com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "404", description = "Prestação de contas não encontrada")
    })
    @PreAuthorize("isAuthenticated()")
    @GetMapping
    public ResponseEntity<List<DocumentLinkResponse>> findAll(@PathVariable UUID accountabilityId) {
        return ResponseEntity.ok(service.findByAccountabilityId(accountabilityId));
    }

    /**
     * Cria um vínculo entre uma nota fiscal e um comprovante de pagamento.
     *
     * @param accountabilityId identificador UUID da accountability
     * @param request          dados do vínculo (IDs da NF e do comprovante)
     * @param userDetails      usuário autenticado que está realizando a vinculação
     * @return vínculo criado com status HTTP 201
     */
    @Operation(summary = "Criar vínculo de documentos", description = "Cria um vínculo entre uma nota fiscal e um comprovante de pagamento")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Vínculo criado com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Documento não encontrado")
    })
    @PreAuthorize("hasAuthority('REVIEW:ACCOUNTABILITY:COMPLETE')")
    @PostMapping
    public ResponseEntity<DocumentLinkResponse> link(
            @PathVariable UUID accountabilityId,
            @RequestBody @Valid DocumentLinkRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.link(accountabilityId, request, userDetails.getUsername()));
    }

    /**
     * Remove um vínculo entre nota fiscal e comprovante de uma accountability.
     *
     * @param accountabilityId identificador UUID da accountability
     * @param linkId           identificador UUID do vínculo a ser removido
     * @return resposta sem conteúdo com status HTTP 204
     */
    @Operation(summary = "Remover vínculo de documentos", description = "Desfaz o vínculo entre uma nota fiscal e um comprovante de pagamento")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Vínculo removido com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Vínculo não encontrado")
    })
    @PreAuthorize("hasAuthority('REVIEW:ACCOUNTABILITY:COMPLETE')")
    @DeleteMapping("/{linkId}")
    public ResponseEntity<Void> unlink(
            @PathVariable UUID accountabilityId,
            @PathVariable UUID linkId) {
        service.unlink(accountabilityId, linkId);
        return ResponseEntity.noContent().build();
    }
}
