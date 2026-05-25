package com.domanitech.accountability.modules.dashboard.controller;

import com.domanitech.accountability.modules.dashboard.response.DashboardResponse;
import com.domanitech.accountability.modules.dashboard.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controller REST responsável por expor o endpoint do painel de métricas do usuário.
 * Acesso restrito a usuários com a permissão {@code DASHBOARD:OVERVIEW:READ}.
 */
@Tag(name = "Dashboard", description = "Painel de métricas consolidadas do usuário autenticado")
@RestController
@RequestMapping("/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService service;

    /**
     * Retorna as métricas consolidadas do painel para o usuário autenticado,
     * incluindo contagens por status, totais financeiros e evolução mensal.
     *
     * @param userDetails informações do usuário autenticado (injetadas pelo Spring Security)
     * @return {@link DashboardResponse} com todas as métricas do painel do usuário
     */
    @Operation(summary = "Obter métricas do painel", description = "Retorna métricas consolidadas incluindo contagens por status, totais financeiros e evolução mensal")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Métricas retornadas com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    @PreAuthorize("hasAuthority('DASHBOARD:OVERVIEW:READ')")
    @GetMapping
    public ResponseEntity<DashboardResponse> getDashboard(
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(service.getDashboard(userDetails.getUsername()));
    }
}
