package com.domanitech.accountability.modules.workflow.runtime.service;

import com.domanitech.accountability.modules.accountabilities.core.entity.AccountabilityEntity;
import com.domanitech.accountability.modules.accountabilities.core.enums.AccountabilityStatus;
import com.domanitech.accountability.modules.accountabilities.core.repository.AccountabilityRepository;
import com.domanitech.accountability.modules.identity.user.entity.UserEntity;
import com.domanitech.accountability.modules.identity.user.repository.UserRepository;
import com.domanitech.accountability.modules.workflow.definition.entity.WorkflowEntity;
import com.domanitech.accountability.modules.workflow.definition.entity.WorkflowRuleEntity;
import com.domanitech.accountability.modules.workflow.definition.entity.WorkflowStepEntity;
import com.domanitech.accountability.modules.workflow.definition.enums.ApproverRole;
import com.domanitech.accountability.modules.workflow.definition.repository.WorkflowRepository;
import com.domanitech.accountability.modules.workflow.definition.repository.WorkflowRuleRepository;
import com.domanitech.accountability.modules.workflow.definition.repository.WorkflowStepRepository;
import com.domanitech.accountability.modules.workflow.runtime.entity.WorkflowInstanceEntity;
import com.domanitech.accountability.modules.workflow.runtime.entity.WorkflowStepExecutionEntity;
import com.domanitech.accountability.modules.workflow.runtime.enums.StepExecutionStatus;
import com.domanitech.accountability.modules.workflow.runtime.enums.WorkflowInstanceStatus;
import com.domanitech.accountability.modules.workflow.runtime.mapper.WorkflowInstanceMapper;
import com.domanitech.accountability.modules.workflow.runtime.repository.WorkflowInstanceRepository;
import com.domanitech.accountability.modules.workflow.runtime.repository.WorkflowStepExecutionRepository;
import com.domanitech.accountability.modules.workflow.runtime.request.ApproveStepRequest;
import com.domanitech.accountability.modules.workflow.runtime.request.RejectStepRequest;
import com.domanitech.accountability.modules.workflow.runtime.response.StepExecutionResponse;
import com.domanitech.accountability.modules.workflow.runtime.response.WorkflowInstanceResponse;
import com.domanitech.accountability.shared.exception.http.ConflictException;
import com.domanitech.accountability.shared.exception.http.ForbiddenException;
import com.domanitech.accountability.shared.exception.http.NotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

/**
 * Motor de execução de workflows de aprovação.
 * Gerencia o ciclo de vida das instâncias de workflow, incluindo início automático por regras,
 * aprovação ad hoc com aprovadores diretos, avanço de etapas com assinatura digital e rejeição.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WorkflowEngineService {

    private final WorkflowRuleRepository workflowRuleRepository;
    private final WorkflowStepRepository workflowStepRepository;
    private final WorkflowInstanceRepository instanceRepository;
    private final WorkflowStepExecutionRepository executionRepository;
    private final AccountabilityRepository accountabilityRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final WorkflowRepository workflowRepository;

    /**
     * Inicia automaticamente um workflow de aprovação para uma accountability com base nas regras configuradas.
     * Seleciona a regra de maior prioridade que corresponda ao tipo e valor da accountability,
     * cria a instância do workflow e gera as execuções de etapa para cada step definido.
     * Se nenhuma regra for encontrada, registra um aviso e retorna {@code null}.
     *
     * @param accountability entidade da prestação de contas que deverá passar pelo workflow
     * @return dados da instância de workflow criada, ou {@code null} se nenhuma regra se aplicar
     */
    @Transactional
    public WorkflowInstanceResponse startWorkflow(AccountabilityEntity accountability) {
        List<WorkflowRuleEntity> matchingRules = workflowRuleRepository.findMatchingRules(
                accountability.getType(),
                accountability.getTotalAmount()
        );

        if (matchingRules.isEmpty()) {
            log.warn("[Workflow] Nenhuma regra configurada para tipo={} valor={} — accountability {} permanece em READY_FOR_APPROVAL sem instância de workflow",
                    accountability.getType(), accountability.getTotalAmount(), accountability.getId());
            return null;
        }

        WorkflowRuleEntity rule = matchingRules.get(0);

        WorkflowInstanceEntity instance = WorkflowInstanceEntity.builder()
                .workflow(rule.getWorkflow())
                .accountability(accountability)
                .status(WorkflowInstanceStatus.IN_PROGRESS)
                .currentStepOrder(1)
                .startedAt(Instant.now())
                .build();

        WorkflowInstanceEntity saved = instanceRepository.save(instance);

        List<WorkflowStepEntity> steps = workflowStepRepository
                .findByWorkflowIdOrderByStepOrderAsc(rule.getWorkflow().getId());

        for (WorkflowStepEntity step : steps) {
            WorkflowStepExecutionEntity exec = WorkflowStepExecutionEntity.builder()
                    .instance(saved)
                    .step(step)
                    .stepOrder(step.getStepOrder())
                    .status(StepExecutionStatus.PENDING)
                    .build();
            saved.getExecutions().add(exec);
        }

        return WorkflowInstanceMapper.toResponse(instanceRepository.save(saved));
    }

    /**
     * Inicia um fluxo de aprovação ad hoc (direta) para uma accountability, sem uso de regras pré-configuradas.
     * Cria um workflow efêmero (inativo no catálogo) com uma etapa por aprovador, na ordem informada.
     *
     * @param accountabilityId ID da prestação de contas a ser aprovada
     * @param approverIds      lista ordenada de IDs dos aprovadores que devem assinar sequencialmente
     * @return dados da instância de workflow criada
     * @throws NotFoundException se a accountability ou algum aprovador não for encontrado
     * @throws ConflictException se a accountability não estiver em READY_FOR_APPROVAL,
     *                           se já existir uma instância ativa ou se nenhum aprovador for informado
     */
    @Transactional
    public WorkflowInstanceResponse startAdHocApproval(UUID accountabilityId, List<UUID> approverIds) {
        AccountabilityEntity accountability = accountabilityRepository.findById(accountabilityId)
                .orElseThrow(() -> new NotFoundException("Accountability not found"));

        if (accountability.getStatus() != AccountabilityStatus.READY_FOR_APPROVAL) {
            throw new ConflictException("Accountability must be in READY_FOR_APPROVAL status to start approval");
        }

        if (instanceRepository.existsByAccountabilityIdAndStatus(accountabilityId, WorkflowInstanceStatus.IN_PROGRESS)) {
            throw new ConflictException("An active approval workflow already exists for this accountability");
        }

        if (approverIds == null || approverIds.isEmpty()) {
            throw new ConflictException("At least one approver is required");
        }

        // Create ephemeral workflow (active=false so it doesn't appear in catalog)
        WorkflowEntity workflow = WorkflowEntity.builder()
                .name("Aprovação Direta")
                .active(false)
                .build();
        WorkflowEntity savedWorkflow = workflowRepository.save(workflow);

        // Create one step per approver
        int order = 1;
        List<WorkflowStepEntity> steps = new ArrayList<>();
        for (UUID approverId : approverIds) {
            UserEntity approver = userRepository.findById(approverId)
                    .orElseThrow(() -> new NotFoundException("User not found: " + approverId));

            WorkflowStepEntity step = WorkflowStepEntity.builder()
                    .workflow(savedWorkflow)
                    .stepOrder(order++)
                    .name(approver.getUsername())
                    .approverRole(ApproverRole.DIRECT)
                    .approverUser(approver)
                    .required(true)
                    .build();
            steps.add(workflowStepRepository.save(step));
        }

        // Create the workflow instance
        WorkflowInstanceEntity instance = WorkflowInstanceEntity.builder()
                .workflow(savedWorkflow)
                .accountability(accountability)
                .status(WorkflowInstanceStatus.IN_PROGRESS)
                .currentStepOrder(1)
                .startedAt(Instant.now())
                .build();
        WorkflowInstanceEntity savedInstance = instanceRepository.save(instance);

        // Create executions for each step
        for (WorkflowStepEntity step : steps) {
            WorkflowStepExecutionEntity exec = WorkflowStepExecutionEntity.builder()
                    .instance(savedInstance)
                    .step(step)
                    .stepOrder(step.getStepOrder())
                    .status(StepExecutionStatus.PENDING)
                    .build();
            savedInstance.getExecutions().add(exec);
        }

        return WorkflowInstanceMapper.toResponse(instanceRepository.save(savedInstance));
    }

    /**
     * Aprova a etapa atual de uma instância de workflow.
     * Valida que a etapa está pendente e é a etapa corrente, verifica a senha de assinatura do aprovador
     * e, se a etapa tiver um aprovador designado, garante que apenas ele pode aprová-la.
     * Após a aprovação, avança o workflow para a próxima etapa ou o conclui, aprovando a accountability.
     *
     * @param instanceId    ID da instância do workflow
     * @param executionId   ID da execução de etapa a ser aprovada
     * @param request       dados da aprovação, incluindo a senha de assinatura e comentário opcional
     * @param approverEmail e-mail do usuário autenticado que está aprovando a etapa
     * @return dados atualizados da execução de etapa
     * @throws NotFoundException  se a instância, a execução ou o aprovador não forem encontrados
     * @throws ConflictException  se a instância não estiver em andamento, a etapa não estiver pendente
     *                            ou não for a etapa corrente, ou se a execução não pertencer à instância
     * @throws ForbiddenException se a senha de assinatura for inválida ou o usuário não for o aprovador designado
     */
    @Transactional
    public StepExecutionResponse approveStep(UUID instanceId, UUID executionId,
                                              ApproveStepRequest request, String approverEmail) {

        WorkflowInstanceEntity instance = instanceRepository.findById(instanceId)
                .orElseThrow(() -> new NotFoundException("Workflow instance not found"));

        if (instance.getStatus() != WorkflowInstanceStatus.IN_PROGRESS) {
            throw new ConflictException("Workflow instance is not in progress");
        }

        WorkflowStepExecutionEntity execution = executionRepository.findById(executionId)
                .orElseThrow(() -> new NotFoundException("Step execution not found"));

        if (!execution.getInstance().getId().equals(instanceId)) {
            throw new ConflictException("Execution does not belong to this workflow instance");
        }

        if (execution.getStatus() != StepExecutionStatus.PENDING) {
            throw new ConflictException("Step is not pending");
        }

        if (execution.getStepOrder() != instance.getCurrentStepOrder()) {
            throw new ConflictException("This step is not the current active step");
        }

        UserEntity approver = userRepository.findByEmail(approverEmail)
                .orElseThrow(() -> new NotFoundException("User not found"));

        if (!passwordEncoder.matches(request.signingPassword(), approver.getPassword())) {
            throw new ForbiddenException("Invalid signing password");
        }

        WorkflowStepEntity stepDef = execution.getStep();
        if (stepDef.getApproverUser() != null &&
                !stepDef.getApproverUser().getId().equals(approver.getId())) {
            throw new ForbiddenException("You are not the designated approver for this step");
        }

        String signature = generateSignature(approver.getId(), instance.getAccountability().getId(),
                execution.getId());

        execution.setStatus(StepExecutionStatus.APPROVED);
        execution.setPerformedBy(approver);
        execution.setComment(request.comment());
        execution.setSignature(signature);
        execution.setExecutedAt(Instant.now());

        executionRepository.save(execution);
        advanceWorkflow(instance);

        return WorkflowInstanceMapper.toStepResponse(execution);
    }

    /**
     * Rejeita a etapa atual de uma instância de workflow, interrompendo todo o fluxo de aprovação.
     * Transita a instância para REJECTED, encerra o workflow e retorna a accountability para UNDER_REVIEW.
     *
     * @param instanceId    ID da instância do workflow
     * @param executionId   ID da execução de etapa a ser rejeitada
     * @param request       dados da rejeição, incluindo o comentário justificando a decisão
     * @param approverEmail e-mail do usuário autenticado que está rejeitando a etapa
     * @return dados atualizados da execução de etapa
     * @throws NotFoundException se a instância, a execução ou o aprovador não forem encontrados
     * @throws ConflictException se a instância não estiver em andamento, a etapa não estiver pendente,
     *                           não for a etapa corrente, ou a execução não pertencer à instância
     */
    @Transactional
    public StepExecutionResponse rejectStep(UUID instanceId, UUID executionId,
                                             RejectStepRequest request, String approverEmail) {

        WorkflowInstanceEntity instance = instanceRepository.findById(instanceId)
                .orElseThrow(() -> new NotFoundException("Workflow instance not found"));

        if (instance.getStatus() != WorkflowInstanceStatus.IN_PROGRESS) {
            throw new ConflictException("Workflow instance is not in progress");
        }

        WorkflowStepExecutionEntity execution = executionRepository.findById(executionId)
                .orElseThrow(() -> new NotFoundException("Step execution not found"));

        if (!execution.getInstance().getId().equals(instanceId)) {
            throw new ConflictException("Execution does not belong to this workflow instance");
        }

        if (execution.getStatus() != StepExecutionStatus.PENDING) {
            throw new ConflictException("Step is not pending");
        }

        if (execution.getStepOrder() != instance.getCurrentStepOrder()) {
            throw new ConflictException("This step is not the current active step");
        }

        UserEntity approver = userRepository.findByEmail(approverEmail)
                .orElseThrow(() -> new NotFoundException("User not found"));

        execution.setStatus(StepExecutionStatus.REJECTED);
        execution.setPerformedBy(approver);
        execution.setComment(request.comment());
        execution.setExecutedAt(Instant.now());

        executionRepository.save(execution);

        instance.setStatus(WorkflowInstanceStatus.REJECTED);
        instance.setFinishedAt(Instant.now());
        instanceRepository.save(instance);

        AccountabilityEntity accountability = instance.getAccountability();
        accountability.setStatus(AccountabilityStatus.UNDER_REVIEW);
        accountabilityRepository.save(accountability);

        return WorkflowInstanceMapper.toStepResponse(execution);
    }

    /**
     * Busca uma instância de workflow pelo seu identificador.
     *
     * @param instanceId ID da instância de workflow
     * @return dados da instância encontrada
     * @throws NotFoundException se a instância não for encontrada
     */
    @Transactional(readOnly = true)
    public WorkflowInstanceResponse getInstance(UUID instanceId) {
        WorkflowInstanceEntity instance = instanceRepository.findById(instanceId)
                .orElseThrow(() -> new NotFoundException("Workflow instance not found"));
        return WorkflowInstanceMapper.toResponse(instance);
    }

    /**
     * Retorna a instância de workflow em andamento para uma accountability específica.
     *
     * @param accountabilityId ID da prestação de contas
     * @return dados da instância de workflow ativa
     * @throws NotFoundException se não houver instância de workflow em andamento para a accountability
     */
    @Transactional(readOnly = true)
    public WorkflowInstanceResponse getByAccountability(UUID accountabilityId) {
        WorkflowInstanceEntity instance = instanceRepository
                .findByAccountabilityIdAndStatus(accountabilityId, WorkflowInstanceStatus.IN_PROGRESS)
                .orElseThrow(() -> new NotFoundException("No active workflow instance for this accountability"));
        return WorkflowInstanceMapper.toResponse(instance);
    }

    /**
     * Retorna todas as instâncias de workflow que estão atualmente em andamento (IN_PROGRESS).
     *
     * @return lista de instâncias de workflow pendentes de aprovação
     */
    @Transactional(readOnly = true)
    public List<WorkflowInstanceResponse> getPendingInstances() {
        return instanceRepository.findByStatus(WorkflowInstanceStatus.IN_PROGRESS).stream()
                .map(WorkflowInstanceMapper::toResponse)
                .toList();
    }

    private void advanceWorkflow(WorkflowInstanceEntity instance) {
        int nextStepOrder = instance.getCurrentStepOrder() + 1;

        boolean hasNextStep = instance.getExecutions().stream()
                .anyMatch(e -> e.getStepOrder() == nextStepOrder);

        if (hasNextStep) {
            instance.setCurrentStepOrder(nextStepOrder);
            instanceRepository.save(instance);
        } else {
            instance.setStatus(WorkflowInstanceStatus.COMPLETED);
            instance.setFinishedAt(Instant.now());
            instanceRepository.save(instance);

            AccountabilityEntity accountability = instance.getAccountability();
            accountability.setStatus(AccountabilityStatus.APPROVED);
            accountabilityRepository.save(accountability);
        }
    }

    private String generateSignature(UUID userId, UUID accountabilityId, UUID executionId) {
        String data = userId + "|" + accountabilityId + "|" + executionId + "|" + Instant.now().toEpochMilli();
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(data.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}
