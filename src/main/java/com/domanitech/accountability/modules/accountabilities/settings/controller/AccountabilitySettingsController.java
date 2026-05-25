package com.domanitech.accountability.modules.accountabilities.settings.controller;

import com.domanitech.accountability.modules.accountabilities.settings.request.UpdateDocumentSettingsRequest;
import com.domanitech.accountability.modules.accountabilities.settings.request.UpdateNotificationSettingsRequest;
import com.domanitech.accountability.modules.accountabilities.settings.request.UpdateValidationSettingsRequest;
import com.domanitech.accountability.modules.accountabilities.settings.response.DocumentSettingsResponse;
import com.domanitech.accountability.modules.accountabilities.settings.response.NotificationSettingsResponse;
import com.domanitech.accountability.modules.accountabilities.settings.response.ValidationSettingsResponse;
import com.domanitech.accountability.modules.accountabilities.settings.service.AccountabilitySettingsService;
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
 * Controller REST para gerenciamento das configurações de uma accountability.
 * Organiza os endpoints em três grupos: documentos, validações e notificações,
 * cada um com operações de leitura e atualização independentes.
 */
@Tag(name = "Configurações da Prestação de Contas", description = "Gerenciamento das configurações de documentos, validações e notificações de uma prestação de contas")
@RestController
@RequestMapping("/accountabilities/{id}/settings")
@RequiredArgsConstructor
public class AccountabilitySettingsController {

    private final AccountabilitySettingsService service;

    // ─── Documents ────────────────────────────────────────────────────────────

    /**
     * Retorna as configurações de documentos de uma accountability.
     *
     * @param id identificador UUID da accountability
     * @return configurações de documentos vigentes
     */
    @Operation(summary = "Obter configurações de documentos", description = "Retorna as configurações de documentos vigentes da prestação de contas")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Configurações retornadas com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Prestação de contas não encontrada")
    })
    @PreAuthorize("hasAuthority('ACCOUNTABILITY:SETTINGS:READ')")
    @GetMapping("/documents")
    public ResponseEntity<DocumentSettingsResponse> getDocumentSettings(@PathVariable UUID id) {
        return ResponseEntity.ok(service.getDocumentSettings(id));
    }

    /**
     * Atualiza as configurações de documentos de uma accountability.
     *
     * @param id  identificador UUID da accountability
     * @param req novos valores para as configurações de documentos
     * @return configurações de documentos atualizadas
     */
    @Operation(summary = "Atualizar configurações de documentos", description = "Atualiza as configurações de documentos da prestação de contas")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Configurações atualizadas com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Prestação de contas não encontrada")
    })
    @PreAuthorize("hasAuthority('ACCOUNTABILITY:SETTINGS:UPDATE')")
    @PutMapping("/documents")
    public ResponseEntity<DocumentSettingsResponse> updateDocumentSettings(
            @PathVariable UUID id,
            @RequestBody UpdateDocumentSettingsRequest req
    ) {
        return ResponseEntity.ok(service.updateDocumentSettings(id, req));
    }

    // ─── Validations ──────────────────────────────────────────────────────────

    /**
     * Retorna as configurações de validação de uma accountability.
     *
     * @param id identificador UUID da accountability
     * @return configurações de validação vigentes
     */
    @Operation(summary = "Obter configurações de validação", description = "Retorna as configurações de validação vigentes da prestação de contas")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Configurações retornadas com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Prestação de contas não encontrada")
    })
    @PreAuthorize("hasAuthority('ACCOUNTABILITY:SETTINGS:READ')")
    @GetMapping("/validations")
    public ResponseEntity<ValidationSettingsResponse> getValidationSettings(@PathVariable UUID id) {
        return ResponseEntity.ok(service.getValidationSettings(id));
    }

    /**
     * Atualiza as configurações de validação de uma accountability.
     *
     * @param id  identificador UUID da accountability
     * @param req novos valores para as configurações de validação
     * @return configurações de validação atualizadas
     */
    @Operation(summary = "Atualizar configurações de validação", description = "Atualiza as configurações de validação da prestação de contas")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Configurações atualizadas com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Prestação de contas não encontrada")
    })
    @PreAuthorize("hasAuthority('ACCOUNTABILITY:SETTINGS:UPDATE')")
    @PutMapping("/validations")
    public ResponseEntity<ValidationSettingsResponse> updateValidationSettings(
            @PathVariable UUID id,
            @RequestBody UpdateValidationSettingsRequest req
    ) {
        return ResponseEntity.ok(service.updateValidationSettings(id, req));
    }

    // ─── Notifications ────────────────────────────────────────────────────────

    /**
     * Retorna as configurações de notificação de uma accountability.
     *
     * @param id identificador UUID da accountability
     * @return configurações de notificação vigentes
     */
    @Operation(summary = "Obter configurações de notificação", description = "Retorna as configurações de notificação vigentes da prestação de contas")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Configurações retornadas com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Prestação de contas não encontrada")
    })
    @PreAuthorize("hasAuthority('ACCOUNTABILITY:SETTINGS:READ')")
    @GetMapping("/notifications")
    public ResponseEntity<NotificationSettingsResponse> getNotificationSettings(@PathVariable UUID id) {
        return ResponseEntity.ok(service.getNotificationSettings(id));
    }

    /**
     * Atualiza as configurações de notificação de uma accountability.
     *
     * @param id  identificador UUID da accountability
     * @param req novos valores para as configurações de notificação
     * @return configurações de notificação atualizadas
     */
    @Operation(summary = "Atualizar configurações de notificação", description = "Atualiza as configurações de notificação da prestação de contas")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Configurações atualizadas com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Prestação de contas não encontrada")
    })
    @PreAuthorize("hasAuthority('ACCOUNTABILITY:SETTINGS:UPDATE')")
    @PutMapping("/notifications")
    public ResponseEntity<NotificationSettingsResponse> updateNotificationSettings(
            @PathVariable UUID id,
            @RequestBody UpdateNotificationSettingsRequest req
    ) {
        return ResponseEntity.ok(service.updateNotificationSettings(id, req));
    }
}
