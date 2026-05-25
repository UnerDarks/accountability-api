package com.domanitech.accountability.modules.reviews.expense.controller;

import com.domanitech.accountability.modules.reviews.expense.request.CommentRequest;
import com.domanitech.accountability.modules.reviews.expense.response.ExpenseReviewResponse;
import com.domanitech.accountability.modules.reviews.expense.service.ExpenseReviewService;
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
 * Controlador REST que expõe os endpoints de revisão de itens de despesa.
 * Permite listar as despesas de um ciclo de revisão e executar ações sobre cada item
 * (aprovar, rejeitar, solicitar informações adicionais ou sinalizar a despesa).
 */
@Tag(name = "Revisão de Itens de Despesa", description = "Gerenciamento da revisão de itens de despesa: listar, aprovar, rejeitar, solicitar informações e sinalizar")
@RestController
@RequestMapping("/reviews/{reviewId}/items")
@RequiredArgsConstructor
public class ExpenseReviewController {

    private final ExpenseReviewService service;

    /**
     * Lista todos os itens de despesa revisados em um ciclo de revisão específico.
     *
     * @param reviewId ID do ciclo de revisão
     * @return lista de revisões de itens de despesa do ciclo
     */
    @Operation(summary = "Listar itens do ciclo de revisão", description = "Retorna todos os itens de despesa de um ciclo de revisão específico")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Itens retornados com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Ciclo de revisão não encontrado")
    })
    @PreAuthorize("hasAuthority('REVIEW:EXPENSE_ITEM:READ')")
    @GetMapping
    public ResponseEntity<List<ExpenseReviewResponse>> getReviewExpenses(
            @PathVariable UUID reviewId
    ) {
        return ResponseEntity.ok(service.getReviewExpenses(reviewId));
    }

    /**
     * Aprova um item de despesa dentro do ciclo de revisão.
     *
     * @param reviewId  ID do ciclo de revisão
     * @param expenseId ID da despesa a ser aprovada
     * @param request   comentário opcional do revisor
     * @param user      usuário autenticado (revisor)
     * @return dados atualizados da revisão do item
     */
    @Operation(summary = "Aprovar item de despesa", description = "Aprova um item de despesa dentro do ciclo de revisão")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Item aprovado com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Ciclo de revisão ou despesa não encontrado")
    })
    @PreAuthorize("hasAuthority('REVIEW:EXPENSE_ITEM:APPROVE')")
    @PostMapping("/{expenseId}/approve")
    public ResponseEntity<ExpenseReviewResponse> approveExpense(
            @PathVariable UUID reviewId,
            @PathVariable UUID expenseId,
            @RequestBody CommentRequest request,
            @AuthenticationPrincipal UserDetails user
    ) {
        return ResponseEntity.ok(service.approveItem(reviewId, expenseId, request.comment(), user.getUsername()));
    }

    /**
     * Rejeita um item de despesa dentro do ciclo de revisão.
     *
     * @param reviewId  ID do ciclo de revisão
     * @param expenseId ID da despesa a ser rejeitada
     * @param request   comentário com a justificativa da rejeição
     * @param user      usuário autenticado (revisor)
     * @return dados atualizados da revisão do item
     */
    @Operation(summary = "Rejeitar item de despesa", description = "Rejeita um item de despesa dentro do ciclo de revisão com justificativa")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Item rejeitado com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Ciclo de revisão ou despesa não encontrado")
    })
    @PreAuthorize("hasAuthority('REVIEW:EXPENSE_ITEM:REJECT')")
    @PostMapping("/{expenseId}/reject")
    public ResponseEntity<ExpenseReviewResponse> rejectExpense(
            @PathVariable UUID reviewId,
            @PathVariable UUID expenseId,
            @RequestBody CommentRequest request,
            @AuthenticationPrincipal UserDetails user
    ) {
        return ResponseEntity.ok(service.rejectItem(reviewId, expenseId, request.comment(), user.getUsername()));
    }

    /**
     * Solicita informações adicionais sobre um item de despesa durante a revisão.
     *
     * @param reviewId  ID do ciclo de revisão
     * @param expenseId ID da despesa sobre a qual se solicita mais informações
     * @param request   descrição das informações necessárias
     * @param user      usuário autenticado (revisor)
     * @return dados atualizados da revisão do item com status NEEDS_INFO
     */
    @Operation(summary = "Solicitar informações adicionais", description = "Solicita informações adicionais sobre um item de despesa durante a revisão, alterando o status para NEEDS_INFO")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Solicitação registrada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Ciclo de revisão ou despesa não encontrado")
    })
    @PreAuthorize("hasAuthority('REVIEW:EXPENSE_ITEM:REQUEST_INFO')")
    @PostMapping("/{expenseId}/needs-info")
    public ResponseEntity<ExpenseReviewResponse> requestMoreInfo(
            @PathVariable UUID reviewId,
            @PathVariable UUID expenseId,
            @RequestBody CommentRequest request,
            @AuthenticationPrincipal UserDetails user
    ) {
        return ResponseEntity.ok(service.requestMoreInfo(reviewId, expenseId, request.comment(), user.getUsername()));
    }

    /**
     * Sinaliza um item de despesa como ponto de atenção (flag) durante a revisão.
     *
     * @param reviewId  ID do ciclo de revisão
     * @param expenseId ID da despesa a ser sinalizada
     * @param request   descrição do ponto de atenção identificado
     * @param user      usuário autenticado (revisor)
     * @return dados atualizados da revisão do item com status FLAGGED
     */
    @Operation(summary = "Sinalizar item de despesa", description = "Sinaliza um item de despesa como ponto de atenção durante a revisão, alterando o status para FLAGGED")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Item sinalizado com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Ciclo de revisão ou despesa não encontrado")
    })
    @PreAuthorize("hasAuthority('REVIEW:EXPENSE_ITEM:FLAG')")
    @PostMapping("/{expenseId}/flag")
    public ResponseEntity<ExpenseReviewResponse> flagExpense(
            @PathVariable UUID reviewId,
            @PathVariable UUID expenseId,
            @RequestBody CommentRequest request,
            @AuthenticationPrincipal UserDetails user
    ) {
        return ResponseEntity.ok(service.flagItem(reviewId, expenseId, request.comment(), user.getUsername()));
    }
}
