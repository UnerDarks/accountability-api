package com.domanitech.accountability.modules.reviews.review.controller;

import com.domanitech.accountability.modules.reviews.review.response.ReviewProgressResponse;
import com.domanitech.accountability.modules.reviews.review.response.ReviewResponse;
import com.domanitech.accountability.modules.reviews.review.service.ReviewQueryService;
import lombok.RequiredArgsConstructor;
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
 * Controlador REST que expõe os endpoints de consulta de ciclos de revisão.
 * Permite listar todos os ciclos, buscar um ciclo específico por ID e obter o progresso
 * de revisão dos itens de despesa de um determinado ciclo.
 */
@Tag(name = "Ciclos de Revisão", description = "Consulta de ciclos de revisão: listar todos, buscar por ID e obter progresso de revisão dos itens")
@RestController
@RequestMapping("/reviews")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewQueryService service;

    /**
     * Retorna todos os ciclos de revisão cadastrados no sistema.
     *
     * @return lista com todos os ciclos de revisão
     */
    @Operation(summary = "Listar ciclos de revisão", description = "Retorna todos os ciclos de revisão cadastrados no sistema")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Ciclos retornados com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    @PreAuthorize("hasAuthority('REVIEW:SESSION:READ')")
    @GetMapping
    public ResponseEntity<List<ReviewResponse>> getReviews() {
        return ResponseEntity.ok(service.getReviews());
    }

    /**
     * Busca um ciclo de revisão específico pelo seu identificador.
     *
     * @param reviewId ID do ciclo de revisão
     * @return dados do ciclo de revisão encontrado
     */
    @Operation(summary = "Buscar ciclo de revisão por ID", description = "Retorna os dados de um ciclo de revisão específico pelo identificador")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Ciclo de revisão encontrado"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Ciclo de revisão não encontrado")
    })
    @PreAuthorize("hasAuthority('REVIEW:SESSION:READ')")
    @GetMapping("/{reviewId}")
    public ResponseEntity<ReviewResponse> getReview(
            @PathVariable UUID reviewId
    ) {
        return ResponseEntity.ok(service.getReview(reviewId));
    }

    /**
     * Retorna o progresso de revisão dos itens de despesa de um ciclo específico,
     * com contagens por status (aprovados, rejeitados, com necessidade de informação, sinalizados e pendentes).
     *
     * @param reviewId ID do ciclo de revisão
     * @return resumo do progresso de revisão
     */
    @Operation(summary = "Progresso do ciclo de revisão", description = "Retorna as contagens de itens por status (aprovados, rejeitados, aguardando informação, sinalizados e pendentes)")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Progresso retornado com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Ciclo de revisão não encontrado")
    })
    @PreAuthorize("hasAuthority('REVIEW:SESSION:READ')")
    @GetMapping("/{reviewId}/progress")
    public ResponseEntity<ReviewProgressResponse> getProgress(
            @PathVariable UUID reviewId
    ) {
        return ResponseEntity.ok(service.getProgress(reviewId));
    }
}