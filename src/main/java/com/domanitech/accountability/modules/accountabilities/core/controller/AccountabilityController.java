package com.domanitech.accountability.modules.accountabilities.core.controller;

import com.domanitech.accountability.modules.accountabilities.comment.request.AddCommentRequest;
import com.domanitech.accountability.modules.accountabilities.comment.response.AccountabilityCommentResponse;
import com.domanitech.accountability.modules.accountabilities.comment.service.AccountabilityCommentService;
import com.domanitech.accountability.modules.accountabilities.details.response.AccountabilityReportDetailsResponse;
import com.domanitech.accountability.modules.accountabilities.details.service.AccountabilityReportDetailsService;
import com.domanitech.accountability.modules.accountabilities.overview.response.AccountabilityOverviewResponse;
import com.domanitech.accountability.modules.accountabilities.overview.service.AccountabilityOverviewService;
import com.domanitech.accountability.modules.accountabilities.core.request.CreateAccountabilityRequest;
import com.domanitech.accountability.modules.accountabilities.core.request.UpdateAccountabilityRequest;
import com.domanitech.accountability.modules.accountabilities.core.response.AccountabilityResponse;
import com.domanitech.accountability.modules.accountabilities.core.service.AccountabilityService;
import com.domanitech.accountability.modules.accountabilities.historic.response.AccountabilityHistoricResponse;
import com.domanitech.accountability.modules.accountabilities.historic.service.AccountabilityHistoricService;
import com.domanitech.accountability.modules.accountabilities.documents.file.response.DocumentReviewResponse;
import com.domanitech.accountability.modules.accountabilities.documents.file.service.AccountabilityDocumentService;
import com.domanitech.accountability.modules.expense.item.response.ExpenseResponse;
import com.domanitech.accountability.modules.expense.item.service.ExpenseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

/**
 * Controller REST responsável pelo gerenciamento de prestações de contas.
 * Expõe endpoints para CRUD, upload de relatório, histórico, comentários,
 * visão geral, detalhes do relatório, despesas e documentos para revisão.
 */
@Tag(name = "Prestações de Contas", description = "Gerenciamento completo de prestações de contas: CRUD, workflow, histórico, comentários, despesas e documentos")
@RestController
@RequestMapping("/accountabilities")
@RequiredArgsConstructor
public class AccountabilityController {

    private final AccountabilityService service;
    private final AccountabilityHistoricService historicService;
    private final AccountabilityCommentService commentService;
    private final AccountabilityOverviewService overviewService;
    private final AccountabilityReportDetailsService reportDetailsService;
    private final ExpenseService expenseService;
    private final AccountabilityDocumentService documentService;

    /**
     * Cria uma nova prestação de contas para o usuário autenticado.
     *
     * @param request dados de criação da accountability
     * @param user    usuário autenticado (extraído do contexto de segurança)
     * @return accountability criada com status HTTP 201
     */
    @Operation(summary = "Criar prestação de contas", description = "Cria uma nova prestação de contas para o usuário autenticado")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Prestação de contas criada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    @PostMapping
    @PreAuthorize("hasAuthority('ACCOUNTABILITY:CORE:CREATE')")
    public ResponseEntity<AccountabilityResponse> create(
            @RequestBody CreateAccountabilityRequest request,
            @AuthenticationPrincipal UserDetails user
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(service.create(request, user.getUsername()));
    }

    /**
     * Retorna todas as prestações de contas cadastradas.
     *
     * @return lista de accountabilities com status HTTP 200
     */
    @Operation(summary = "Listar prestações de contas", description = "Retorna todas as prestações de contas cadastradas")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Lista retornada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    @GetMapping
    @PreAuthorize("hasAuthority('ACCOUNTABILITY:CORE:READ')")
    public ResponseEntity<List<AccountabilityResponse>> getAll() {
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(service.findAll());
    }

    /**
     * Retorna uma accountability pelo seu identificador único.
     *
     * @param id identificador UUID da accountability
     * @return accountability encontrada com status HTTP 200
     */
    @Operation(summary = "Buscar prestação de contas por ID", description = "Retorna uma prestação de contas pelo identificador")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Prestação de contas encontrada"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Prestação de contas não encontrada")
    })
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('ACCOUNTABILITY:CORE:READ')")
    public ResponseEntity<AccountabilityResponse> getById(
            @PathVariable UUID id
            ) {
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(service.findById(id));
    }

    /**
     * Atualiza os dados de uma accountability existente.
     *
     * @param id      identificador UUID da accountability
     * @param request dados de atualização
     * @return accountability atualizada com status HTTP 200
     */
    @Operation(summary = "Atualizar prestação de contas", description = "Atualiza os dados de uma prestação de contas existente")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Prestação de contas atualizada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Prestação de contas não encontrada")
    })
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('ACCOUNTABILITY:CORE:UPDATE')")
    public ResponseEntity<AccountabilityResponse> update(
            @PathVariable UUID id,
            @RequestBody UpdateAccountabilityRequest request
    ) {
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(service.update(id, request));
    }

    /**
     * Cancela (exclusão lógica) uma accountability pelo seu identificador.
     *
     * @param id identificador UUID da accountability a ser cancelada
     * @return resposta sem conteúdo com status HTTP 204
     */
    @Operation(summary = "Cancelar prestação de contas", description = "Realiza a exclusão lógica de uma prestação de contas")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Prestação de contas cancelada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Prestação de contas não encontrada")
    })
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('ACCOUNTABILITY:CORE:DELETE')")
    public ResponseEntity<Void> delete(
            @PathVariable UUID id
    ) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    // ── Report upload ─────────────────────────────────────────────────────────

    /**
     * Realiza o upload do arquivo de relatório de uma accountability.
     *
     * @param id   identificador UUID da accountability
     * @param file arquivo de relatório (multipart)
     * @return accountability atualizada com os metadados do relatório
     */
    @Operation(summary = "Upload do relatório", description = "Faz upload do arquivo de relatório de uma prestação de contas")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Relatório enviado com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Prestação de contas não encontrada")
    })
    @PostMapping("/{id}/report")
    @PreAuthorize("hasAuthority('ACCOUNTABILITY:CORE:UPDATE')")
    public ResponseEntity<AccountabilityResponse> uploadReport(
            @PathVariable UUID id,
            @RequestParam("file") MultipartFile file
    ) {
        return ResponseEntity.ok(service.uploadReport(id, file));
    }

    // ── Expenses (document tab) ───────────────────────────────────────────────

    /**
     * Retorna todas as despesas vinculadas a uma accountability.
     *
     * @param id identificador UUID da accountability
     * @return lista de despesas associadas
     */
    @Operation(summary = "Listar despesas da prestação de contas", description = "Retorna todas as despesas vinculadas a uma prestação de contas")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Lista retornada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Prestação de contas não encontrada")
    })
    @GetMapping("/{id}/expenses")
    @PreAuthorize("hasAuthority('EXPENSE:ITEM:READ')")
    public ResponseEntity<List<ExpenseResponse>> getExpenses(
            @PathVariable UUID id
    ) {
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(expenseService.findAllByAccountabilityId(id));
    }

    // ── Workflow ──────────────────────────────────────────────────────────────

    /**
     * Submete uma accountability para análise, alterando seu status para SUBMITTED.
     *
     * @param id          identificador UUID da accountability
     * @param userDetails usuário autenticado que está realizando a submissão
     * @return resposta sem conteúdo com status HTTP 200
     */
    @Operation(summary = "Submeter para revisão", description = "Submete a prestação de contas para análise, alterando o status para SUBMITTED")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Submetida para revisão com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Prestação de contas não encontrada")
    })
    @PostMapping("/{id}/submit")
    @PreAuthorize("hasAuthority('ACCOUNTABILITY:CORE:UPDATE')")
    public ResponseEntity<Void> startReview(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        service.sendToReview(id, userDetails.getUsername());
        return ResponseEntity.ok().build();
    }

    // ── Histórico ─────────────────────────────────────────────────────────────

    /**
     * Retorna o histórico de transições de status de uma accountability, em ordem cronológica.
     *
     * @param id identificador UUID da accountability
     * @return lista de entradas do histórico
     */
    @Operation(summary = "Histórico da prestação de contas", description = "Retorna o histórico de transições de status em ordem cronológica")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Histórico retornado com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Prestação de contas não encontrada")
    })
    @GetMapping("/{id}/historic")
    @PreAuthorize("hasAuthority('ACCOUNTABILITY:CORE:READ')")
    public ResponseEntity<List<AccountabilityHistoricResponse>> getHistoric(
            @PathVariable UUID id
    ) {
        return ResponseEntity.ok(historicService.findByAccountabilityId(id));
    }

    // ── Comentários ───────────────────────────────────────────────────────────

    /**
     * Retorna todos os comentários de uma accountability, em ordem cronológica.
     *
     * @param id identificador UUID da accountability
     * @return lista de comentários associados
     */
    @Operation(summary = "Listar comentários", description = "Retorna todos os comentários de uma prestação de contas em ordem cronológica")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Comentários retornados com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Prestação de contas não encontrada")
    })
    @GetMapping("/{id}/comments")
    @PreAuthorize("hasAuthority('ACCOUNTABILITY:CORE:READ')")
    public ResponseEntity<List<AccountabilityCommentResponse>> getComments(
            @PathVariable UUID id
    ) {
        return ResponseEntity.ok(commentService.findByAccountabilityId(id));
    }

    /**
     * Adiciona um comentário a uma accountability.
     *
     * @param id          identificador UUID da accountability
     * @param request     conteúdo do comentário a ser adicionado
     * @param userDetails usuário autenticado que está comentando
     * @return comentário criado com status HTTP 201
     */
    @Operation(summary = "Adicionar comentário", description = "Adiciona um comentário a uma prestação de contas")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Comentário adicionado com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Prestação de contas não encontrada")
    })
    @PostMapping("/{id}/comments")
    @PreAuthorize("hasAuthority('ACCOUNTABILITY:CORE:UPDATE')")
    public ResponseEntity<AccountabilityCommentResponse> addComment(
            @PathVariable UUID id,
            @RequestBody @jakarta.validation.Valid AddCommentRequest request,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(commentService.add(id, request, userDetails.getUsername()));
    }

    // ── Visão Geral ───────────────────────────────────────────────────────────

    /**
     * Retorna a visão geral (overview) de uma accountability, com métricas agregadas de
     * documentos, pastas, linhas do relatório e notas fiscais vinculadas.
     *
     * @param id identificador UUID da accountability
     * @return objeto de visão geral com os totais calculados
     */
    @Operation(summary = "Visão geral", description = "Retorna métricas agregadas de documentos, pastas e notas fiscais da prestação de contas")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Visão geral retornada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Prestação de contas não encontrada")
    })
    @GetMapping("/{id}/overview")
    @PreAuthorize("hasAuthority('ACCOUNTABILITY:CORE:READ')")
    public ResponseEntity<AccountabilityOverviewResponse> getOverview(
            @PathVariable UUID id
    ) {
        return ResponseEntity.ok(overviewService.getOverview(id));
    }

    // ── Detalhes do Relatório ─────────────────────────────────────────────────

    /**
     * Retorna as linhas detalhadas do relatório Excel importado para uma accountability,
     * incluindo os documentos digitalizados vinculados a cada linha.
     *
     * @param id identificador UUID da accountability
     * @return lista de linhas do relatório com documentos associados
     */
    @Operation(summary = "Detalhes do relatório", description = "Retorna as linhas do relatório Excel com documentos digitalizados vinculados")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Detalhes retornados com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Prestação de contas não encontrada")
    })
    @GetMapping("/{id}/report-details")
    @PreAuthorize("hasAuthority('ACCOUNTABILITY:CORE:READ')")
    public ResponseEntity<List<AccountabilityReportDetailsResponse>> getReportDetails(
            @PathVariable UUID id
    ) {
        return ResponseEntity.ok(reportDetailsService.findByAccountabilityId(id));
    }

    // ── Documentos para revisão ───────────────────────────────────────────────

    /**
     * Retorna todos os documentos de uma accountability agrupados com dados de OCR e
     * contagem de flags abertas, para uso na tela de revisão.
     *
     * @param id identificador UUID da accountability
     * @return lista de documentos enriquecidos com informações de OCR e flags
     */
    @Operation(summary = "Documentos para revisão", description = "Retorna documentos da prestação de contas com dados de OCR e flags para tela de revisão")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Documentos retornados com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Prestação de contas não encontrada")
    })
    @GetMapping("/{id}/documents")
    @PreAuthorize("hasAuthority('ACCOUNTABILITY:CORE:READ')")
    public ResponseEntity<List<DocumentReviewResponse>> getDocuments(
            @PathVariable UUID id
    ) {
        return ResponseEntity.ok(documentService.findByAccountabilityId(id));
    }
}
