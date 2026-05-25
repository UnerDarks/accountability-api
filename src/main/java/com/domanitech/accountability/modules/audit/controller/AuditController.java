package com.domanitech.accountability.modules.audit.controller;

import com.domanitech.accountability.modules.audit.enums.AuditAction;
import com.domanitech.accountability.modules.audit.response.AuditLogResponse;
import com.domanitech.accountability.modules.audit.service.AuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import java.time.Instant;

/**
 * Controller REST responsável por expor os endpoints de consulta do log de auditoria.
 * Acesso restrito a usuários com a permissão {@code AUDIT:LOG:READ}.
 */
@Tag(name = "Auditoria", description = "Consulta paginada do log de auditoria com filtros por ação, tipo de entidade, período e busca livre")
@RestController
@RequestMapping("/audit")
@RequiredArgsConstructor
public class AuditController {

    private final AuditService service;

    /**
     * Lista os registros de auditoria com suporte a filtros opcionais e paginação.
     * Os resultados são ordenados por data de criação de forma decrescente (padrão).
     *
     * @param pageable   paginação e ordenação da requisição
     * @param action     filtra por tipo de ação (opcional)
     * @param entityType filtra pelo tipo de entidade (opcional)
     * @param search     busca livre em nome do ator e descrição (opcional)
     * @param from       data/hora de início do intervalo, no formato ISO-8601 (opcional)
     * @param to         data/hora de fim do intervalo, no formato ISO-8601 (opcional)
     * @return página de {@link AuditLogResponse} com os registros encontrados
     */
    @Operation(summary = "Listar log de auditoria", description = "Retorna registros de auditoria paginados com filtros opcionais por ação, tipo de entidade, período e busca livre")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Log de auditoria retornado com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    @PreAuthorize("hasAuthority('AUDIT:LOG:READ')")
    @GetMapping
    public ResponseEntity<Page<AuditLogResponse>> list(
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable,
            @RequestParam(required = false) AuditAction action,
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to
    ) {
        return ResponseEntity.ok(service.findAll(pageable, action, entityType, search, from, to));
    }
}
