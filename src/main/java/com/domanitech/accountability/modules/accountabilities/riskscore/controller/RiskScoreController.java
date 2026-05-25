package com.domanitech.accountability.modules.accountabilities.riskscore.controller;

import com.domanitech.accountability.modules.accountabilities.riskscore.response.RiskScoreResponse;
import com.domanitech.accountability.modules.accountabilities.riskscore.service.RiskScoreService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import java.util.UUID;

/**
 * Controller REST para cálculo e consulta do score de risco de uma accountability.
 * Retorna uma pontuação de 0 a 100 acompanhada do nível de risco e do detalhamento
 * por componente (OCR, flags, divergência financeira, cobertura documental e vínculos NF).
 */
@Tag(name = "Score de Risco", description = "Cálculo e consulta do score de risco de uma prestação de contas (0 a 100)")
@RestController
@RequestMapping("/accountabilities")
@RequiredArgsConstructor
public class RiskScoreController {

    private final RiskScoreService riskScoreService;

    /**
     * Calcula e retorna o score de risco de uma accountability.
     * A pontuação varia de 0 (máximo risco) a 100 (sem risco), e inclui o detalhamento
     * por cada componente avaliado.
     *
     * @param id identificador UUID da accountability
     * @return score de risco com nível ({@code LOW}, {@code MEDIUM}, {@code HIGH}, {@code CRITICAL})
     *         e breakdown por componente
     */
    @Operation(summary = "Calcular score de risco", description = "Calcula e retorna o score de risco de 0 a 100 com nível de risco e detalhamento por componente")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Score de risco calculado com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Prestação de contas não encontrada")
    })
    @PreAuthorize("hasAuthority('ACCOUNTABILITY:RISK_SCORE:READ')")
    @GetMapping("/{id}/risk-score")
    public ResponseEntity<RiskScoreResponse> getRiskScore(
            @PathVariable UUID id
    ) {
        return ResponseEntity.ok(riskScoreService.calculate(id));
    }
}
