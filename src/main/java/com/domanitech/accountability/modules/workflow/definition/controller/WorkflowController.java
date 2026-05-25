package com.domanitech.accountability.modules.workflow.definition.controller;

import com.domanitech.accountability.modules.workflow.definition.request.AddRuleRequest;
import com.domanitech.accountability.modules.workflow.definition.request.AddStepRequest;
import com.domanitech.accountability.modules.workflow.definition.request.CreateWorkflowRequest;
import com.domanitech.accountability.modules.workflow.definition.response.WorkflowResponse;
import com.domanitech.accountability.modules.workflow.definition.service.WorkflowService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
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
 * Controlador REST que expõe os endpoints de gerenciamento de definições de workflow.
 * Permite criar, consultar, adicionar etapas e regras, e desativar workflows de aprovação.
 */
@Tag(name = "Definições de Workflow", description = "Gerenciamento de definições de workflow de aprovação: criar, consultar, adicionar etapas e regras, e desativar")
@RestController
@RequestMapping("/workflows")
@RequiredArgsConstructor
public class WorkflowController {

    private final WorkflowService workflowService;

    /**
     * Cria um novo workflow de aprovação.
     *
     * @param request dados de criação do workflow (nome e descrição)
     * @return dados do workflow criado com status 201 Created
     */
    @Operation(summary = "Criar workflow", description = "Cria um novo workflow de aprovação com nome e descrição")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Workflow criado com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    @PreAuthorize("hasAuthority('WORKFLOW:DEFINITION:CREATE')")
    @PostMapping
    public ResponseEntity<WorkflowResponse> create(@RequestBody @Valid CreateWorkflowRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(workflowService.create(request));
    }

    /**
     * Retorna todos os workflows cadastrados no sistema.
     *
     * @return lista de todos os workflows
     */
    @Operation(summary = "Listar workflows", description = "Retorna todos os workflows de aprovação cadastrados no sistema")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Workflows retornados com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    @PreAuthorize("hasAuthority('WORKFLOW:DEFINITION:READ')")
    @GetMapping
    public ResponseEntity<List<WorkflowResponse>> findAll() {
        return ResponseEntity.ok(workflowService.findAll());
    }

    /**
     * Busca um workflow específico pelo seu identificador.
     *
     * @param id ID do workflow
     * @return dados do workflow encontrado
     */
    @Operation(summary = "Buscar workflow por ID", description = "Retorna os dados de um workflow específico pelo identificador")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Workflow encontrado"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Workflow não encontrado")
    })
    @PreAuthorize("hasAuthority('WORKFLOW:DEFINITION:READ')")
    @GetMapping("/{id}")
    public ResponseEntity<WorkflowResponse> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(workflowService.findById(id));
    }

    /**
     * Adiciona uma nova etapa de aprovação a um workflow existente.
     *
     * @param id      ID do workflow ao qual a etapa será adicionada
     * @param request dados da etapa (nome, ordem, papel do aprovador e se é obrigatória)
     * @return dados atualizados do workflow com a nova etapa e status 201 Created
     */
    @Operation(summary = "Adicionar etapa ao workflow", description = "Adiciona uma nova etapa de aprovação a um workflow existente")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Etapa adicionada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Workflow não encontrado")
    })
    @PreAuthorize("hasAuthority('WORKFLOW:DEFINITION:UPDATE')")
    @PostMapping("/{id}/steps")
    public ResponseEntity<WorkflowResponse> addStep(@PathVariable UUID id,
                                                     @RequestBody @Valid AddStepRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(workflowService.addStep(id, request));
    }

    /**
     * Adiciona uma regra de ativação a um workflow existente.
     *
     * @param id      ID do workflow ao qual a regra será adicionada
     * @param request dados da regra (tipo de accountability, faixa de valor e prioridade)
     * @return dados atualizados do workflow com a nova regra e status 201 Created
     */
    @Operation(summary = "Adicionar regra ao workflow", description = "Adiciona uma regra de ativação a um workflow existente (tipo de prestação, faixa de valor e prioridade)")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Regra adicionada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Workflow não encontrado")
    })
    @PreAuthorize("hasAuthority('WORKFLOW:DEFINITION:UPDATE')")
    @PostMapping("/{id}/rules")
    public ResponseEntity<WorkflowResponse> addRule(@PathVariable UUID id,
                                                     @RequestBody @Valid AddRuleRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(workflowService.addRule(id, request));
    }

    /**
     * Desativa um workflow, impedindo que ele seja selecionado para novos fluxos de aprovação.
     *
     * @param id ID do workflow a ser desativado
     * @return resposta 204 No Content em caso de sucesso
     */
    @Operation(summary = "Desativar workflow", description = "Desativa um workflow impedindo que seja selecionado para novos fluxos de aprovação")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Workflow desativado com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Workflow não encontrado")
    })
    @PreAuthorize("hasAuthority('WORKFLOW:DEFINITION:DEACTIVATE')")
    @DeleteMapping("/{id}/deactivate")
    public ResponseEntity<Void> deactivate(@PathVariable UUID id) {
        workflowService.deactivate(id);
        return ResponseEntity.noContent().build();
    }
}
