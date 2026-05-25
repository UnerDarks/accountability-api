package com.domanitech.accountability.modules.reviews.accountability.service;

import com.domanitech.accountability.modules.accountabilities.core.entity.AccountabilityEntity;
import com.domanitech.accountability.modules.accountabilities.core.enums.AccountabilityStatus;
import com.domanitech.accountability.modules.accountabilities.core.repository.AccountabilityRepository;
import com.domanitech.accountability.modules.accountabilities.historic.service.AccountabilityHistoricService;
import com.domanitech.accountability.modules.expense.item.repository.ExpenseRepository;
import com.domanitech.accountability.modules.identity.user.entity.UserEntity;
import com.domanitech.accountability.modules.identity.user.repository.UserRepository;
import com.domanitech.accountability.modules.reviews.accountability.entity.AccountabilityReviewEntity;
import com.domanitech.accountability.modules.reviews.accountability.enums.AccountabilityReviewStatus;
import com.domanitech.accountability.modules.reviews.accountability.mapper.AccountabilityReviewMapper;
import com.domanitech.accountability.modules.reviews.accountability.repository.AccountabilityReviewRepository;
import com.domanitech.accountability.modules.reviews.accountability.response.AccountabilityReviewResponse;
import com.domanitech.accountability.modules.reviews.action.enums.ReviewActionType;
import com.domanitech.accountability.modules.reviews.action.service.ReviewActionService;
import com.domanitech.accountability.modules.reviews.expense.enums.ExpenseReviewStatus;
import com.domanitech.accountability.modules.reviews.expense.repository.ExpenseReviewRepository;
import com.domanitech.accountability.modules.workflow.runtime.service.WorkflowEngineService;
import com.domanitech.accountability.shared.exception.http.ConflictException;
import com.domanitech.accountability.shared.exception.http.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Serviço responsável pelo ciclo de vida da revisão de prestações de contas.
 * Gerencia as transições de status (início, retorno ao financeiro, conclusão, aprovação e rejeição),
 * registrando ações e histórico a cada etapa.
 */
@Service
@RequiredArgsConstructor
public class AccountabilityReviewService {

    private final AccountabilityRepository accountabilityRepository;
    private final ExpenseRepository expenseRepository;
    private final ExpenseReviewRepository expenseReviewRepository;
    private final AccountabilityReviewRepository repository;
    private final UserRepository userRepository;
    private final ReviewActionService reviewActionService;
    private final WorkflowEngineService workflowEngineService;
    private final AccountabilityHistoricService historicService;

    // ── Start review ──────────────────────────────────────────────────────────

    /**
     * Inicia um ciclo de revisão para a accountability informada.
     * Reutiliza uma revisão PENDING existente ou cria uma nova, transitando o status
     * da accountability para UNDER_REVIEW e registrando a ação no log.
     *
     * @param accountabilityId ID da prestação de contas a ser revisada
     * @param userEmail        e-mail do revisor que está iniciando a revisão
     * @return dados da revisão criada ou atualizada
     * @throws NotFoundException  se a accountability ou o usuário não forem encontrados
     * @throws ConflictException  se a accountability não puder ir para revisão ou já houver uma revisão ativa
     */
    @Transactional
    public AccountabilityReviewResponse startReview(UUID accountabilityId, String userEmail) {

        AccountabilityEntity accountability = accountabilityRepository.findById(accountabilityId)
                .orElseThrow(() -> new NotFoundException("Accountability not found"));

        if (!accountability.getStatus().canGoToReview()) {
            throw new ConflictException("Accountability cannot be sent to review");
        }

        // Bloqueia apenas se já existe uma review IN_PROGRESS (revisor já está atuando)
        boolean alreadyInProgress = repository.existsByAccountabilityIdAndStatusIn(
                accountabilityId,
                List.of(AccountabilityReviewStatus.IN_PROGRESS)
        );

        if (alreadyInProgress) {
            throw new ConflictException("Accountability already has an active review");
        }

        UserEntity reviewer = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new NotFoundException("User not found"));

        AccountabilityStatus previousStatus = accountability.getStatus();

        // Reaproveita review PENDING existente (criada pelo fluxo legado) ou cria uma nova
        AccountabilityReviewEntity review = repository
                .findFirstByAccountabilityIdAndStatus(accountabilityId, AccountabilityReviewStatus.PENDING)
                .orElseGet(() -> AccountabilityReviewEntity.builder()
                        .accountability(accountability)
                        .build());

        review.setReviewer(reviewer);
        review.setStatus(AccountabilityReviewStatus.IN_PROGRESS);
        review.setStartedAt(Instant.now());

        accountability.setStatus(AccountabilityStatus.UNDER_REVIEW);
        accountabilityRepository.save(accountability);
        AccountabilityReviewEntity saved = repository.save(review);

        reviewActionService.log(accountability, ReviewActionType.SENT_TO_REVIEW, reviewer, null,
                "{\"reviewId\":\"" + saved.getId() + "\"}");

        // Histórico
        historicService.record(
                accountability,
                previousStatus,
                AccountabilityStatus.UNDER_REVIEW,
                reviewer.getId(),
                reviewer.getUsername(),
                AccountabilityHistoricService.ROLE_REVISOR,
                null
        );

        return AccountabilityReviewMapper.toResponse(saved);
    }

    // ── Return to finance (ajuste) ────────────────────────────────────────────

    /**
     * Devolve a prestação de contas ao financeiro para ajustes.
     * Transita o status da accountability para ADJUSTMENT_REQUESTED e encerra o ciclo de revisão
     * com status RETURNED_TO_FINANCE, registrando o comentário e a ação no log.
     *
     * @param reviewId ID do ciclo de revisão em andamento
     * @param comment  motivo ou orientação para o ajuste solicitado
     * @return dados atualizados da revisão
     * @throws NotFoundException se a revisão não for encontrada
     * @throws ConflictException se a revisão não estiver em andamento (IN_PROGRESS)
     */
    @Transactional
    public AccountabilityReviewResponse returnToFinance(UUID reviewId, String comment) {

        AccountabilityReviewEntity review = repository.findById(reviewId)
                .orElseThrow(() -> new NotFoundException("Review not found"));

        if (review.getStatus() != AccountabilityReviewStatus.IN_PROGRESS) {
            throw new ConflictException("Review is not in progress");
        }

        review.setStatus(AccountabilityReviewStatus.RETURNED_TO_FINANCE);
        review.setComment(comment);
        review.setFinishedAt(Instant.now());

        AccountabilityEntity accountability = review.getAccountability();
        AccountabilityStatus previousStatus = accountability.getStatus();
        accountability.setStatus(AccountabilityStatus.ADJUSTMENT_REQUESTED);

        accountabilityRepository.save(accountability);
        AccountabilityReviewEntity saved = repository.save(review);

        reviewActionService.log(accountability, ReviewActionType.RETURNED_TO_FINANCE,
                review.getReviewer(), comment, null);

        // Histórico
        historicService.record(
                accountability,
                previousStatus,
                AccountabilityStatus.ADJUSTMENT_REQUESTED,
                review.getReviewer().getId(),
                review.getReviewer().getUsername(),
                AccountabilityHistoricService.ROLE_REVISOR,
                comment
        );

        return AccountabilityReviewMapper.toResponse(saved);
    }

    // ── Approve ───────────────────────────────────────────────────────────────

    /**
     * Aprova a prestação de contas após a revisão estar concluída.
     * Exige que o ciclo de revisão esteja no status COMPLETED antes de prosseguir,
     * transitando tanto a revisão quanto a accountability para o status APPROVED.
     *
     * @param reviewId ID do ciclo de revisão a ser aprovado
     * @return dados atualizados da revisão
     * @throws NotFoundException se a revisão não for encontrada
     * @throws ConflictException se a revisão não estiver no status COMPLETED
     */
    @Transactional
    public AccountabilityReviewResponse approve(UUID reviewId) {

        AccountabilityReviewEntity review = repository.findById(reviewId)
                .orElseThrow(() -> new NotFoundException("Review not found"));

        if (review.getStatus() != AccountabilityReviewStatus.COMPLETED) {
            throw new ConflictException("Review must be completed before approval");
        }

        review.setStatus(AccountabilityReviewStatus.APPROVED);
        review.setFinishedAt(Instant.now());

        AccountabilityEntity accountability = review.getAccountability();
        AccountabilityStatus previousStatus = accountability.getStatus();
        accountability.setStatus(AccountabilityStatus.APPROVED);

        accountabilityRepository.save(accountability);
        AccountabilityReviewEntity saved = repository.save(review);

        // Histórico
        historicService.record(
                accountability,
                previousStatus,
                AccountabilityStatus.APPROVED,
                review.getReviewer().getId(),
                review.getReviewer().getUsername(),
                AccountabilityHistoricService.ROLE_APROVADOR,
                null
        );

        return AccountabilityReviewMapper.toResponse(saved);
    }

    // ── Reject ────────────────────────────────────────────────────────────────

    /**
     * Rejeita a prestação de contas durante o ciclo de revisão em andamento.
     * Transita a accountability e o ciclo de revisão para o status REJECTED,
     * registrando o comentário de justificativa.
     *
     * @param reviewId ID do ciclo de revisão em andamento
     * @param comment  justificativa da rejeição
     * @return dados atualizados da revisão
     * @throws NotFoundException se a revisão não for encontrada
     * @throws ConflictException se a revisão não estiver em andamento (IN_PROGRESS)
     */
    @Transactional
    public AccountabilityReviewResponse reject(UUID reviewId, String comment) {

        AccountabilityReviewEntity review = repository.findById(reviewId)
                .orElseThrow(() -> new NotFoundException("Review not found"));

        if (review.getStatus() != AccountabilityReviewStatus.IN_PROGRESS) {
            throw new ConflictException("Review is not in progress");
        }

        review.setStatus(AccountabilityReviewStatus.REJECTED);
        review.setComment(comment);
        review.setFinishedAt(Instant.now());

        AccountabilityEntity accountability = review.getAccountability();
        AccountabilityStatus previousStatus = accountability.getStatus();
        accountability.setStatus(AccountabilityStatus.REJECTED);

        accountabilityRepository.save(accountability);
        AccountabilityReviewEntity saved = repository.save(review);

        // Histórico
        historicService.record(
                accountability,
                previousStatus,
                AccountabilityStatus.REJECTED,
                review.getReviewer().getId(),
                review.getReviewer().getUsername(),
                AccountabilityHistoricService.ROLE_APROVADOR,
                comment
        );

        return AccountabilityReviewMapper.toResponse(saved);
    }

    // ── Complete review ───────────────────────────────────────────────────────

    /**
     * Conclui o ciclo de revisão após todos os itens de despesa terem sido aprovados.
     * Valida que a quantidade de itens aprovados é igual ao total de despesas da accountability;
     * em seguida, transita a accountability para READY_FOR_APPROVAL e dispara o workflow de aprovação.
     *
     * @param reviewId ID do ciclo de revisão em andamento
     * @return dados atualizados da revisão
     * @throws NotFoundException se a revisão não for encontrada
     * @throws ConflictException se a revisão não estiver em andamento ou se houver despesas não aprovadas
     */
    @Transactional
    public AccountabilityReviewResponse completeReview(UUID reviewId) {

        AccountabilityReviewEntity review = repository.findById(reviewId)
                .orElseThrow(() -> new NotFoundException("Review not found"));

        if (review.getStatus() != AccountabilityReviewStatus.IN_PROGRESS) {
            throw new ConflictException("Review is not in progress");
        }

        long totalExpenses = expenseRepository.countByAccountabilityId(
                review.getAccountability().getId()
        );

        long approvedItems = expenseReviewRepository.countByReviewIdAndStatus(
                reviewId, ExpenseReviewStatus.APPROVED
        );

        if (approvedItems < totalExpenses) {
            throw new ConflictException(
                    "Cannot complete review. Not all expense items have been approved.");
        }

        review.setStatus(AccountabilityReviewStatus.COMPLETED);
        review.setFinishedAt(Instant.now());

        AccountabilityEntity accountability = review.getAccountability();
        AccountabilityStatus previousStatus = accountability.getStatus();
        accountability.setStatus(AccountabilityStatus.READY_FOR_APPROVAL);

        accountabilityRepository.save(accountability);
        AccountabilityReviewEntity saved = repository.save(review);

        reviewActionService.log(accountability, ReviewActionType.REVIEW_COMPLETED,
                review.getReviewer(), null,
                "{\"reviewId\":\"" + reviewId + "\"}");

        workflowEngineService.startWorkflow(accountability);

        // Histórico
        historicService.record(
                accountability,
                previousStatus,
                AccountabilityStatus.READY_FOR_APPROVAL,
                review.getReviewer().getId(),
                review.getReviewer().getUsername(),
                AccountabilityHistoricService.ROLE_REVISOR,
                null
        );

        return AccountabilityReviewMapper.toResponse(saved);
    }

    // ── Query ─────────────────────────────────────────────────────────────────

    /**
     * Retorna o histórico completo de ciclos de revisão de uma prestação de contas,
     * ordenado cronologicamente do mais antigo para o mais recente.
     *
     * @param accountabilityId ID da prestação de contas
     * @return lista de revisões ordenadas por data de criação ascendente
     */
    @Transactional(readOnly = true)
    public List<AccountabilityReviewResponse> getReviewHistory(UUID accountabilityId) {
        return repository.findByAccountabilityIdOrderByCreatedAtAsc(accountabilityId)
                .stream()
                .map(AccountabilityReviewMapper::toResponse)
                .toList();
    }
}
