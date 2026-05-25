package com.domanitech.accountability.modules.reviews.accountability.controller;

import com.domanitech.accountability.modules.reviews.accountability.request.CommentRequest;
import com.domanitech.accountability.modules.reviews.accountability.response.AccountabilityReviewResponse;
import com.domanitech.accountability.modules.reviews.accountability.service.AccountabilityReviewService;
import lombok.RequiredArgsConstructor;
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
 * Controlador REST que expõe os endpoints de revisão de prestações de contas.
 * Permite iniciar, concluir, aprovar, rejeitar e retornar ao financeiro uma revisão,
 * além de consultar o histórico de revisões de uma accountability.
 */
@Tag(name = "Revisão de Prestações de Contas", description = "Gerenciamento do ciclo de revisão: iniciar, concluir, aprovar, rejeitar, retornar ao financeiro e consultar histórico")
@RestController
@RequestMapping("/accountabilities")
@RequiredArgsConstructor
public class AccountabilityReviewController {

    private final AccountabilityReviewService service;

    /**
     * Inicia o ciclo de revisão de uma prestação de contas.
     *
     * @param id   ID da accountability a ser revisada
     * @param user usuário autenticado que assumirá o papel de revisor
     * @return dados do ciclo de revisão iniciado
     */
    @Operation(summary = "Iniciar revisão", description = "Inicia o ciclo de revisão de uma prestação de contas atribuindo o revisor autenticado")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Revisão iniciada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Prestação de contas não encontrada")
    })
    @PreAuthorize("hasAuthority('REVIEW:ACCOUNTABILITY:START')")
    @PostMapping("/{id}/start-review")
    public ResponseEntity<AccountabilityReviewResponse> startReview(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails user
    ) {
        return ResponseEntity.ok(service.startReview(id, user.getUsername()));
    }

    /**
     * Retorna a prestação de contas ao financeiro para ajustes, encerrando o ciclo atual.
     *
     * @param reviewId ID do ciclo de revisão em andamento
     * @param request  comentário com a justificativa ou orientação para ajuste
     * @return dados atualizados do ciclo de revisão
     */
    @Operation(summary = "Retornar ao financeiro", description = "Encerra o ciclo de revisão atual e retorna a prestação de contas ao financeiro para ajustes")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Prestação de contas retornada ao financeiro com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Ciclo de revisão não encontrado")
    })
    @PreAuthorize("hasAuthority('REVIEW:ACCOUNTABILITY:RETURN')")
    @PostMapping("/reviews/{reviewId}/return-to-finance")
    public ResponseEntity<AccountabilityReviewResponse> returnToFinance(
            @PathVariable UUID reviewId,
            @RequestBody CommentRequest request
    ) {
        return ResponseEntity.ok(service.returnToFinance(reviewId, request.comment()));
    }

    /**
     * Conclui o ciclo de revisão após todos os itens de despesa terem sido aprovados.
     * Transita a accountability para READY_FOR_APPROVAL e dispara o workflow de aprovação.
     *
     * @param reviewId ID do ciclo de revisão a ser concluído
     * @return dados atualizados do ciclo de revisão
     */
    @Operation(summary = "Concluir revisão", description = "Conclui o ciclo de revisão e transita a prestação de contas para READY_FOR_APPROVAL, disparando o workflow de aprovação")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Revisão concluída com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Ciclo de revisão não encontrado")
    })
    @PreAuthorize("hasAuthority('REVIEW:ACCOUNTABILITY:COMPLETE')")
    @PostMapping("/reviews/{reviewId}/complete")
    public ResponseEntity<AccountabilityReviewResponse> completeReview(
            @PathVariable UUID reviewId
    ) {
        return ResponseEntity.ok(service.completeReview(reviewId));
    }

    /**
     * Aprova a prestação de contas, exigindo que a revisão esteja no status COMPLETED.
     *
     * @param reviewId ID do ciclo de revisão concluído
     * @return dados atualizados do ciclo de revisão com status APPROVED
     */
    @Operation(summary = "Aprovar prestação de contas", description = "Aprova a prestação de contas exigindo que o ciclo de revisão esteja no status COMPLETED")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Prestação de contas aprovada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Ciclo de revisão não encontrado")
    })
    @PreAuthorize("hasAuthority('REVIEW:ACCOUNTABILITY:APPROVE')")
    @PostMapping("/reviews/{reviewId}/approve")
    public ResponseEntity<AccountabilityReviewResponse> approveReview(
            @PathVariable UUID reviewId
    ) {
        return ResponseEntity.ok(service.approve(reviewId));
    }

    /**
     * Rejeita a prestação de contas durante a revisão em andamento.
     *
     * @param reviewId ID do ciclo de revisão em andamento
     * @param request  comentário com a justificativa da rejeição
     * @return dados atualizados do ciclo de revisão com status REJECTED
     */
    @Operation(summary = "Rejeitar prestação de contas", description = "Rejeita a prestação de contas durante a revisão em andamento com comentário de justificativa")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Prestação de contas rejeitada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Ciclo de revisão não encontrado")
    })
    @PreAuthorize("hasAuthority('REVIEW:ACCOUNTABILITY:REJECT')")
    @PostMapping("/reviews/{reviewId}/reject")
    public ResponseEntity<AccountabilityReviewResponse> rejectReview(
            @PathVariable UUID reviewId,
            @RequestBody CommentRequest request
    ) {
        return ResponseEntity.ok(service.reject(reviewId, request.comment()));
    }

    /**
     * Retorna o histórico completo de ciclos de revisão de uma accountability, ordenado cronologicamente.
     *
     * @param id ID da accountability
     * @return lista de ciclos de revisão ordenados por data de criação ascendente
     */
    @Operation(summary = "Histórico de revisões", description = "Retorna todos os ciclos de revisão de uma prestação de contas em ordem cronológica")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Histórico retornado com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Prestação de contas não encontrada")
    })
    @PreAuthorize("hasAuthority('REVIEW:ACCOUNTABILITY:READ')")
    @GetMapping("/{id}/review-history")
    public ResponseEntity<List<AccountabilityReviewResponse>> getReviewHistory(
            @PathVariable UUID id
    ) {
        return ResponseEntity.ok(service.getReviewHistory(id));
    }
}
