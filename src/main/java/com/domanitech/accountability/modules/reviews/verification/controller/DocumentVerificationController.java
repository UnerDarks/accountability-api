package com.domanitech.accountability.modules.reviews.verification.controller;

import com.domanitech.accountability.modules.reviews.verification.response.DocumentVerificationResponse;
import com.domanitech.accountability.modules.reviews.verification.service.DocumentVerificationService;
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
 * Controlador REST que expõe os endpoints de verificação de documentos em ciclos de revisão.
 * Permite listar documentos verificados, marcar um documento como verificado e desfazer a verificação.
 */
@Tag(name = "Verificação de Documentos", description = "Gerenciamento da verificação de documentos em ciclos de revisão: listar, marcar e desmarcar documentos verificados")
@RestController
@RequestMapping("/accountabilities/reviews")
@RequiredArgsConstructor
public class DocumentVerificationController {

    private final DocumentVerificationService verificationService;

    /**
     * Retorna a lista de IDs de documentos que já foram verificados em um ciclo de revisão.
     *
     * @param reviewId ID do ciclo de revisão
     * @return lista de IDs dos documentos verificados
     */
    @Operation(summary = "Listar documentos verificados", description = "Retorna a lista de IDs de documentos já verificados em um ciclo de revisão")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Documentos verificados retornados com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Ciclo de revisão não encontrado")
    })
    @PreAuthorize("hasAuthority('REVIEW:DOCUMENT_VERIFICATION:READ')")
    @GetMapping("/{reviewId}/verified-documents")
    public ResponseEntity<List<UUID>> getVerifiedDocuments(
            @PathVariable UUID reviewId
    ) {
        return ResponseEntity.ok(verificationService.getVerifiedDocumentIds(reviewId));
    }

    /**
     * Marca um documento como verificado dentro de um ciclo de revisão (operação idempotente).
     * Caso o documento já tenha sido verificado, retorna o registro existente sem duplicar.
     *
     * @param reviewId   ID do ciclo de revisão
     * @param documentId ID do documento a ser marcado como verificado
     * @param user       usuário autenticado que está realizando a verificação
     * @return dados da verificação criada com status 201 Created
     */
    @Operation(summary = "Marcar documento como verificado", description = "Marca um documento como verificado dentro de um ciclo de revisão (operação idempotente)")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Documento marcado como verificado com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Ciclo de revisão ou documento não encontrado")
    })
    @PreAuthorize("hasAuthority('REVIEW:DOCUMENT_VERIFICATION:VERIFY')")
    @PostMapping("/{reviewId}/documents/{documentId}/verify")
    public ResponseEntity<DocumentVerificationResponse> markVerified(
            @PathVariable UUID reviewId,
            @PathVariable UUID documentId,
            @AuthenticationPrincipal UserDetails user
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(verificationService.markVerified(reviewId, documentId, user.getUsername()));
    }

    /**
     * Remove a verificação de um documento em um ciclo de revisão (desmarcar).
     *
     * @param reviewId   ID do ciclo de revisão
     * @param documentId ID do documento cuja verificação deve ser removida
     * @return resposta 204 No Content em caso de sucesso
     */
    @Operation(summary = "Desmarcar documento verificado", description = "Remove a marcação de verificação de um documento em um ciclo de revisão")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Verificação removida com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Ciclo de revisão ou documento não encontrado")
    })
    @PreAuthorize("hasAuthority('REVIEW:DOCUMENT_VERIFICATION:UNVERIFY')")
    @DeleteMapping("/{reviewId}/documents/{documentId}/verify")
    public ResponseEntity<Void> unmarkVerified(
            @PathVariable UUID reviewId,
            @PathVariable UUID documentId
    ) {
        verificationService.unmarkVerified(reviewId, documentId);
        return ResponseEntity.noContent().build();
    }
}
