package com.domanitech.accountability.modules.workflow.runtime.controller;

import com.domanitech.accountability.modules.workflow.runtime.request.ApproveStepRequest;
import com.domanitech.accountability.modules.workflow.runtime.request.RejectStepRequest;
import com.domanitech.accountability.modules.workflow.runtime.request.StartApprovalRequest;
import com.domanitech.accountability.modules.workflow.runtime.response.StepExecutionResponse;
import com.domanitech.accountability.modules.workflow.runtime.response.WorkflowInstanceResponse;
import com.domanitech.accountability.modules.workflow.runtime.service.WorkflowEngineService;
import jakarta.validation.Valid;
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
 * Controlador REST responsável pela execução e consulta de instâncias de workflow em tempo de execução.
 * Expõe endpoints para consultar instâncias, listar aprovações pendentes, aprovar ou rejeitar etapas
 * e iniciar um fluxo de aprovação ad hoc para uma prestação de contas.
 */
@Tag(name = "Execução de Workflow", description = "Execução e consulta de instâncias de workflow: consultar, listar pendentes, aprovar ou rejeitar etapas e iniciar aprovação ad hoc")
@RestController
@RequiredArgsConstructor
public class WorkflowApprovalController {

    private final WorkflowEngineService workflowEngineService;

    /**
     * Busca uma instância de workflow pelo seu identificador.
     *
     * @param instanceId ID da instância de workflow
     * @return dados da instância de workflow encontrada
     */
    @Operation(summary = "Buscar instância de workflow", description = "Retorna os dados de uma instância de workflow pelo identificador")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Instância encontrada"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Instância não encontrada")
    })
    @PreAuthorize("hasAuthority('WORKFLOW:INSTANCE:READ')")
    @GetMapping("/workflow-instances/{instanceId}")
    public ResponseEntity<WorkflowInstanceResponse> getInstance(@PathVariable UUID instanceId) {
        return ResponseEntity.ok(workflowEngineService.getInstance(instanceId));
    }

    /**
     * Retorna a instância de workflow em andamento para uma accountability específica.
     *
     * @param accountabilityId ID da prestação de contas
     * @return dados da instância de workflow ativa associada à accountability
     */
    @Operation(summary = "Instância de workflow da prestação de contas", description = "Retorna a instância de workflow em andamento associada a uma prestação de contas")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Instância retornada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Instância não encontrada para a prestação de contas")
    })
    @PreAuthorize("hasAuthority('WORKFLOW:INSTANCE:READ')")
    @GetMapping("/accountabilities/{accountabilityId}/workflow-instance")
    public ResponseEntity<WorkflowInstanceResponse> getByAccountability(@PathVariable UUID accountabilityId) {
        return ResponseEntity.ok(workflowEngineService.getByAccountability(accountabilityId));
    }

    /**
     * Retorna todas as instâncias de workflow que estão atualmente em andamento (pendentes de aprovação).
     *
     * @return lista de instâncias de workflow com status IN_PROGRESS
     */
    @Operation(summary = "Listar instâncias pendentes", description = "Retorna todas as instâncias de workflow com status IN_PROGRESS, pendentes de aprovação")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Instâncias pendentes retornadas com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    @PreAuthorize("hasAuthority('WORKFLOW:INSTANCE:READ')")
    @GetMapping("/workflow-instances/pending")
    public ResponseEntity<List<WorkflowInstanceResponse>> getPending() {
        return ResponseEntity.ok(workflowEngineService.getPendingInstances());
    }

    /**
     * Aprova a etapa atual de uma instância de workflow, avançando para a próxima ou concluindo o fluxo.
     *
     * @param instanceId  ID da instância de workflow
     * @param executionId ID da execução de etapa a ser aprovada
     * @param request     dados da aprovação (senha de assinatura e comentário opcional)
     * @param user        usuário autenticado que está executando a aprovação
     * @return dados atualizados da execução de etapa
     */
    @Operation(summary = "Aprovar etapa do workflow", description = "Aprova a etapa atual de uma instância de workflow, avançando para a próxima ou concluindo o fluxo")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Etapa aprovada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Instância ou execução de etapa não encontrada")
    })
    @PreAuthorize("hasAuthority('WORKFLOW:INSTANCE:APPROVE')")
    @PostMapping("/workflow-instances/{instanceId}/executions/{executionId}/approve")
    public ResponseEntity<StepExecutionResponse> approve(
            @PathVariable UUID instanceId,
            @PathVariable UUID executionId,
            @RequestBody @Valid ApproveStepRequest request,
            @AuthenticationPrincipal UserDetails user) {
        return ResponseEntity.ok(workflowEngineService.approveStep(instanceId, executionId, request, user.getUsername()));
    }

    /**
     * Rejeita a etapa atual de uma instância de workflow, interrompendo todo o fluxo de aprovação
     * e retornando a accountability para o status UNDER_REVIEW.
     *
     * @param instanceId  ID da instância de workflow
     * @param executionId ID da execução de etapa a ser rejeitada
     * @param request     dados da rejeição (comentário com a justificativa)
     * @param user        usuário autenticado que está executando a rejeição
     * @return dados atualizados da execução de etapa
     */
    @Operation(summary = "Rejeitar etapa do workflow", description = "Rejeita a etapa atual interrompendo o fluxo de aprovação e retornando a prestação de contas para UNDER_REVIEW")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Etapa rejeitada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Instância ou execução de etapa não encontrada")
    })
    @PreAuthorize("hasAuthority('WORKFLOW:INSTANCE:REJECT')")
    @PostMapping("/workflow-instances/{instanceId}/executions/{executionId}/reject")
    public ResponseEntity<StepExecutionResponse> reject(
            @PathVariable UUID instanceId,
            @PathVariable UUID executionId,
            @RequestBody @Valid RejectStepRequest request,
            @AuthenticationPrincipal UserDetails user) {
        return ResponseEntity.ok(workflowEngineService.rejectStep(instanceId, executionId, request, user.getUsername()));
    }

    /**
     * Inicia um fluxo de aprovação ad hoc (direta) para uma accountability,
     * criando um workflow efêmero com os aprovadores informados em ordem sequencial.
     *
     * @param accountabilityId ID da prestação de contas em READY_FOR_APPROVAL
     * @param request          lista ordenada de IDs dos aprovadores diretos
     * @return dados da instância de workflow criada
     */
    @Operation(summary = "Iniciar aprovação ad hoc", description = "Inicia um fluxo de aprovação direta para uma prestação de contas criando um workflow efêmero com aprovadores em ordem sequencial")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Aprovação ad hoc iniciada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Prestação de contas não encontrada")
    })
    @PreAuthorize("hasAuthority('REVIEW:ACCOUNTABILITY:COMPLETE')")
    @PostMapping("/accountabilities/{accountabilityId}/start-approval")
    public ResponseEntity<WorkflowInstanceResponse> startApproval(
            @PathVariable UUID accountabilityId,
            @RequestBody @Valid StartApprovalRequest request) {
        return ResponseEntity.ok(workflowEngineService.startAdHocApproval(accountabilityId, request.approverIds()));
    }
}
