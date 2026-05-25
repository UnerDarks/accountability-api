package com.domanitech.accountability.modules.reviews.action.controller;

import com.domanitech.accountability.modules.reviews.action.response.ReviewActionResponse;
import com.domanitech.accountability.modules.reviews.action.service.ReviewActionService;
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
 * Controlador REST que expõe o histórico de ações de revisão de uma prestação de contas.
 * Permite consultar todas as ações registradas (log de auditoria) para uma accountability específica.
 */
@Tag(name = "Ações de Revisão", description = "Consulta do histórico de ações de revisão registradas para uma prestação de contas")
@RestController
@RequestMapping("/accountabilities/{id}/review-actions")
@RequiredArgsConstructor
public class ReviewActionController {

    private final ReviewActionService service;

    /**
     * Retorna todas as ações de revisão registradas para uma prestação de contas,
     * ordenadas cronologicamente.
     *
     * @param id ID da accountability cujas ações serão listadas
     * @return lista de ações de revisão
     */
    @Operation(summary = "Listar ações de revisão", description = "Retorna todas as ações de revisão registradas para uma prestação de contas em ordem cronológica")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Ações retornadas com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Prestação de contas não encontrada")
    })
    @PreAuthorize("hasAuthority('REVIEW:ACTION:READ')")
    @GetMapping
    public ResponseEntity<List<ReviewActionResponse>> getReviewActions(
            @PathVariable UUID id
    ) {
        return ResponseEntity.ok(service.getByAccountability(id));
    }
}
