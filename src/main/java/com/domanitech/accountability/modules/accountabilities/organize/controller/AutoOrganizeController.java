package com.domanitech.accountability.modules.accountabilities.organize.controller;

import com.domanitech.accountability.modules.accountabilities.organize.request.AutoOrganizeRequest;
import com.domanitech.accountability.modules.accountabilities.organize.response.AutoOrganizeResponse;
import com.domanitech.accountability.modules.accountabilities.organize.service.AutoOrganizeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import java.util.UUID;

/**
 * Controller REST para organização automática de documentos de uma accountability.
 * Reorganiza os documentos em pastas de acordo com a estratégia escolhida
 * (por tipo, por data ou por fornecedor).
 */
@Tag(name = "Organização Automática", description = "Reorganização automática de documentos em pastas por tipo, data ou fornecedor")
@RestController
@RequestMapping("/accountabilities/{id}/auto-organize")
@RequiredArgsConstructor
public class AutoOrganizeController {

    private final AutoOrganizeService service;

    /**
     * Executa a organização automática dos documentos de uma accountability.
     *
     * @param id      identificador UUID da accountability
     * @param request dados da requisição contendo a estratégia de organização desejada
     * @return resultado da organização com o número de pastas criadas e documentos movidos
     */
    @Operation(summary = "Organizar documentos automaticamente", description = "Reorganiza os documentos em pastas de acordo com a estratégia escolhida (por tipo, por data ou por fornecedor)")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Organização realizada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Prestação de contas não encontrada")
    })
    @PreAuthorize("hasAuthority('ACCOUNTABILITY:DOCUMENT:ORGANIZE')")
    @PostMapping
    public ResponseEntity<AutoOrganizeResponse> organize(
            @PathVariable UUID id,
            @Valid @RequestBody AutoOrganizeRequest request
    ) {
        return ResponseEntity.ok(service.organize(id, request.strategy()));
    }
}
