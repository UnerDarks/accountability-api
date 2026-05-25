package com.domanitech.accountability.modules.workflow.definition.service;

import com.domanitech.accountability.modules.identity.user.entity.UserEntity;
import com.domanitech.accountability.modules.identity.user.repository.UserRepository;
import com.domanitech.accountability.modules.workflow.definition.entity.WorkflowEntity;
import com.domanitech.accountability.modules.workflow.definition.entity.WorkflowRuleEntity;
import com.domanitech.accountability.modules.workflow.definition.entity.WorkflowStepEntity;
import com.domanitech.accountability.modules.workflow.definition.mapper.WorkflowMapper;
import com.domanitech.accountability.modules.workflow.definition.repository.WorkflowRepository;
import com.domanitech.accountability.modules.workflow.definition.request.AddRuleRequest;
import com.domanitech.accountability.modules.workflow.definition.request.AddStepRequest;
import com.domanitech.accountability.modules.workflow.definition.request.CreateWorkflowRequest;
import com.domanitech.accountability.modules.workflow.definition.response.WorkflowResponse;
import com.domanitech.accountability.shared.exception.http.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Serviço responsável pela gestão das definições de workflows de aprovação.
 * Permite criar workflows, adicionar etapas (steps) e regras de ativação,
 * além de consultar e desativar workflows existentes.
 */
@Service
@RequiredArgsConstructor
public class WorkflowService {

    private final WorkflowRepository workflowRepository;
    private final UserRepository userRepository;

    /**
     * Cria um novo workflow de aprovação com nome e descrição.
     *
     * @param request dados de criação do workflow (nome e descrição)
     * @return dados do workflow criado
     */
    @Transactional
    public WorkflowResponse create(CreateWorkflowRequest request) {
        WorkflowEntity workflow = WorkflowEntity.builder()
                .name(request.name())
                .description(request.description())
                .build();
        return WorkflowMapper.toResponse(workflowRepository.save(workflow));
    }

    /**
     * Retorna todos os workflows cadastrados no sistema.
     *
     * @return lista de todos os workflows
     */
    @Transactional(readOnly = true)
    public List<WorkflowResponse> findAll() {
        return workflowRepository.findAll().stream()
                .map(WorkflowMapper::toResponse)
                .toList();
    }

    /**
     * Busca um workflow pelo seu identificador.
     *
     * @param id ID do workflow
     * @return dados do workflow encontrado
     * @throws NotFoundException se nenhum workflow for encontrado com o ID informado
     */
    @Transactional(readOnly = true)
    public WorkflowResponse findById(UUID id) {
        return workflowRepository.findById(id)
                .map(WorkflowMapper::toResponse)
                .orElseThrow(() -> new NotFoundException("Workflow not found"));
    }

    /**
     * Adiciona uma etapa (step) a um workflow existente.
     * Permite definir nome, ordem, papel do aprovador e se a etapa é obrigatória.
     * Caso um aprovador específico seja informado, valida sua existência antes de associá-lo.
     *
     * @param workflowId ID do workflow ao qual a etapa será adicionada
     * @param request    dados da nova etapa (nome, ordem, papel do aprovador, etc.)
     * @return dados atualizados do workflow com a nova etapa
     * @throws NotFoundException se o workflow ou o usuário aprovador não forem encontrados
     */
    @Transactional
    public WorkflowResponse addStep(UUID workflowId, AddStepRequest request) {
        WorkflowEntity workflow = workflowRepository.findById(workflowId)
                .orElseThrow(() -> new NotFoundException("Workflow not found"));

        UserEntity approverUser = null;
        if (request.approverUserId() != null) {
            approverUser = userRepository.findById(request.approverUserId())
                    .orElseThrow(() -> new NotFoundException("Approver user not found"));
        }

        WorkflowStepEntity step = WorkflowStepEntity.builder()
                .workflow(workflow)
                .name(request.name())
                .stepOrder(request.stepOrder())
                .approverRole(request.approverRole())
                .approverUser(approverUser)
                .required(request.required())
                .build();

        workflow.getSteps().add(step);
        return WorkflowMapper.toResponse(workflowRepository.save(workflow));
    }

    /**
     * Adiciona uma regra de ativação a um workflow existente.
     * A regra define para qual tipo de accountability e faixa de valor o workflow deve ser acionado.
     *
     * @param workflowId ID do workflow ao qual a regra será adicionada
     * @param request    dados da regra (tipo de accountability, valor mínimo/máximo e prioridade)
     * @return dados atualizados do workflow com a nova regra
     * @throws NotFoundException se o workflow não for encontrado
     */
    @Transactional
    public WorkflowResponse addRule(UUID workflowId, AddRuleRequest request) {
        WorkflowEntity workflow = workflowRepository.findById(workflowId)
                .orElseThrow(() -> new NotFoundException("Workflow not found"));

        WorkflowRuleEntity rule = WorkflowRuleEntity.builder()
                .workflow(workflow)
                .accountabilityType(request.accountabilityType())
                .minAmount(request.minAmount())
                .maxAmount(request.maxAmount())
                .priority(request.priority())
                .build();

        workflow.getRules().add(rule);
        return WorkflowMapper.toResponse(workflowRepository.save(workflow));
    }

    /**
     * Desativa um workflow, impedindo que ele seja selecionado para novos fluxos de aprovação.
     *
     * @param workflowId ID do workflow a ser desativado
     * @throws NotFoundException se o workflow não for encontrado
     */
    @Transactional
    public void deactivate(UUID workflowId) {
        WorkflowEntity workflow = workflowRepository.findById(workflowId)
                .orElseThrow(() -> new NotFoundException("Workflow not found"));
        workflow.setActive(false);
        workflowRepository.save(workflow);
    }
}
