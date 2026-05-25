package com.domanitech.accountability.modules.accountabilities.reconciliation.controller;

import com.domanitech.accountability.modules.accountabilities.reconciliation.DocumentMatchingService;
import com.domanitech.accountability.modules.accountabilities.reconciliation.response.DebugMatchResult;
import com.domanitech.accountability.modules.accountabilities.reconciliation.response.ReconciliationResponse;
import com.domanitech.accountability.modules.accountabilities.reconciliation.service.ReconciliationService;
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
 * Controller REST para conciliação de documentos de uma accountability.
 * Expõe o endpoint de conciliação automática NF ↔ Comprovante e um endpoint
 * de debug para re-match forçado com resultado detalhado por documento.
 */
@Tag(name = "Conciliação", description = "Conciliação automática entre notas fiscais e comprovantes de pagamento de uma prestação de contas")
@RestController
@RequestMapping("/accountabilities")
@RequiredArgsConstructor
public class ReconciliationController {

    private final ReconciliationService reconciliationService;
    private final DocumentMatchingService documentMatchingService;

    /**
     * Executa e retorna a conciliação entre notas fiscais e comprovantes de uma accountability.
     * O resultado é cacheado e reutilizado enquanto não houver alterações nos documentos.
     *
     * @param id identificador UUID da accountability
     * @return relatório de conciliação com itens classificados e totais
     */
    @Operation(summary = "Conciliar documentos", description = "Executa a conciliação automática entre notas fiscais e comprovantes e retorna o relatório")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Relatório de conciliação retornado com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Prestação de contas não encontrada")
    })
    @PreAuthorize("hasAuthority('ACCOUNTABILITY:RECONCILIATION:READ')")
    @GetMapping("/{id}/reconciliation")
    public ResponseEntity<ReconciliationResponse> getReconciliation(@PathVariable UUID id) {
        return ResponseEntity.ok(reconciliationService.reconcile(id));
    }

    /**
     * Endpoint de diagnóstico: força o re-match de todos os documentos da accountability e
     * retorna o resultado detalhado por documento, indicando qual tier foi utilizado
     * (número normalizado ou valor + data) ou o motivo de não ter havido match.
     * Persiste as alterações de {@code hasDocument} no banco de dados.
     *
     * @param id identificador UUID da accountability
     * @return lista com o resultado de matching de cada documento avaliado
     */
    @Operation(summary = "Re-match forçado (diagnóstico)", description = "Força o re-match de todos os documentos e retorna resultado detalhado por documento")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Re-match realizado com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "404", description = "Prestação de contas não encontrada")
    })
    @PostMapping("/{id}/debug/rematch")
    public ResponseEntity<List<DebugMatchResult>> debugRematch(@PathVariable UUID id) {
        return ResponseEntity.ok(documentMatchingService.debugRematch(id));
    }
}
