package com.domanitech.accountability.modules.reviews.expense.service;

import com.domanitech.accountability.modules.expense.item.entity.ExpenseEntity;
import com.domanitech.accountability.modules.expense.item.repository.ExpenseRepository;
import com.domanitech.accountability.modules.identity.user.entity.UserEntity;
import com.domanitech.accountability.modules.identity.user.repository.UserRepository;
import com.domanitech.accountability.modules.reviews.accountability.entity.AccountabilityReviewEntity;
import com.domanitech.accountability.modules.reviews.accountability.repository.AccountabilityReviewRepository;
import com.domanitech.accountability.modules.reviews.expense.entity.ExpenseReviewEntity;
import com.domanitech.accountability.modules.reviews.expense.enums.ExpenseReviewStatus;
import com.domanitech.accountability.modules.reviews.expense.mapper.ExpenseReviewMapper;
import com.domanitech.accountability.modules.reviews.expense.repository.ExpenseReviewRepository;
import com.domanitech.accountability.modules.reviews.expense.response.ExpenseReviewResponse;
import com.domanitech.accountability.modules.reviews.action.enums.ReviewActionType;
import com.domanitech.accountability.modules.reviews.action.service.ReviewActionService;
import com.domanitech.accountability.shared.exception.http.ConflictException;
import com.domanitech.accountability.shared.exception.http.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Serviço responsável pela revisão individual de itens de despesa dentro de um ciclo de revisão.
 * Permite aprovar, rejeitar, solicitar mais informações ou sinalizar (flag) cada despesa,
 * criando ou reutilizando o registro de revisão do item de forma idempotente.
 */
@Service
@RequiredArgsConstructor
public class ExpenseReviewService {

    private final ExpenseReviewRepository repository;
    private final ExpenseRepository expenseRepository;
    private final AccountabilityReviewRepository reviewRepository;
    private final UserRepository userRepository;
    private final ReviewActionService reviewActionService;

    /**
     * Retorna todos os registros de revisão de itens de despesa pertencentes a um ciclo de revisão.
     *
     * @param reviewId ID do ciclo de revisão
     * @return lista de revisões de itens de despesa do ciclo informado
     */
    @Transactional(readOnly = true)
    public List<ExpenseReviewResponse> getReviewExpenses(UUID reviewId) {
        return repository.findByReviewId(reviewId)
                .stream()
                .map(ExpenseReviewMapper::toResponse)
                .toList();
    }

    /**
     * Aprova um item de despesa dentro de um ciclo de revisão.
     * Cria ou atualiza o registro de revisão do item com status APPROVED e registra a ação no log.
     *
     * @param reviewId      ID do ciclo de revisão
     * @param expenseId     ID da despesa a ser aprovada
     * @param comment       comentário opcional do revisor
     * @param reviewerEmail e-mail do revisor autenticado
     * @return dados atualizados da revisão do item
     * @throws NotFoundException se o ciclo, a despesa ou o revisor não forem encontrados
     * @throws ConflictException se a despesa não pertencer à accountability em revisão
     */
    @Transactional
    public ExpenseReviewResponse approveItem(UUID reviewId, UUID expenseId, String comment, String reviewerEmail) {

        AccountabilityReviewEntity review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new NotFoundException("Review not found"));

        ExpenseEntity expense = expenseRepository.findById(expenseId)
                .orElseThrow(() -> new NotFoundException("Expense not found"));

        validateExpenseBelongsToReview(expense, review);

        UserEntity reviewer = userRepository.findByEmail(reviewerEmail)
                .orElseThrow(() -> new NotFoundException("Reviewer not found"));

        ExpenseReviewEntity itemReview = getOrCreateItemReview(review, expense, reviewer);
        itemReview.setReviewer(reviewer);
        itemReview.setStatus(ExpenseReviewStatus.APPROVED);
        itemReview.setComment(comment);
        itemReview.setRequiresDocumentFix(false);
        itemReview.setReviewedAt(Instant.now());

        ExpenseReviewEntity saved = repository.save(itemReview);
        reviewActionService.log(review.getAccountability(), ReviewActionType.ITEM_APPROVED, reviewer, comment,
                "{\"expenseId\":\"" + expenseId + "\"}");

        return ExpenseReviewMapper.toResponse(saved);
    }

    /**
     * Rejeita um item de despesa dentro de um ciclo de revisão.
     * Marca o item com status REJECTED e sinaliza que requer correção documental,
     * registrando a ação no log de revisão.
     *
     * @param reviewId      ID do ciclo de revisão
     * @param expenseId     ID da despesa a ser rejeitada
     * @param comment       justificativa da rejeição
     * @param reviewerEmail e-mail do revisor autenticado
     * @return dados atualizados da revisão do item
     * @throws NotFoundException se o ciclo, a despesa ou o revisor não forem encontrados
     * @throws ConflictException se a despesa não pertencer à accountability em revisão
     */
    @Transactional
    public ExpenseReviewResponse rejectItem(UUID reviewId, UUID expenseId, String comment, String reviewerEmail) {

        AccountabilityReviewEntity review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new NotFoundException("Review not found"));

        ExpenseEntity expense = expenseRepository.findById(expenseId)
                .orElseThrow(() -> new NotFoundException("Expense not found"));

        validateExpenseBelongsToReview(expense, review);

        UserEntity reviewer = userRepository.findByEmail(reviewerEmail)
                .orElseThrow(() -> new NotFoundException("Reviewer not found"));

        ExpenseReviewEntity itemReview = getOrCreateItemReview(review, expense, reviewer);
        itemReview.setReviewer(reviewer);
        itemReview.setStatus(ExpenseReviewStatus.REJECTED);
        itemReview.setComment(comment);
        itemReview.setRequiresDocumentFix(true);
        itemReview.setReviewedAt(Instant.now());

        ExpenseReviewEntity saved = repository.save(itemReview);
        reviewActionService.log(review.getAccountability(), ReviewActionType.ITEM_REJECTED, reviewer, comment,
                "{\"expenseId\":\"" + expenseId + "\"}");

        return ExpenseReviewMapper.toResponse(saved);
    }

    /**
     * Solicita informações adicionais sobre um item de despesa durante a revisão.
     * Atualiza o status do item para NEEDS_INFO e marca que requer correção documental.
     *
     * @param reviewId      ID do ciclo de revisão
     * @param expenseId     ID da despesa sobre a qual se solicita mais informações
     * @param comment       descrição das informações solicitadas
     * @param reviewerEmail e-mail do revisor autenticado
     * @return dados atualizados da revisão do item
     * @throws NotFoundException se o ciclo, a despesa ou o revisor não forem encontrados
     * @throws ConflictException se a despesa não pertencer à accountability em revisão
     */
    @Transactional
    public ExpenseReviewResponse requestMoreInfo(UUID reviewId, UUID expenseId, String comment, String reviewerEmail) {

        AccountabilityReviewEntity review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new NotFoundException("Review not found"));

        ExpenseEntity expense = expenseRepository.findById(expenseId)
                .orElseThrow(() -> new NotFoundException("Expense not found"));

        validateExpenseBelongsToReview(expense, review);

        UserEntity reviewer = userRepository.findByEmail(reviewerEmail)
                .orElseThrow(() -> new NotFoundException("Reviewer not found"));

        ExpenseReviewEntity itemReview = getOrCreateItemReview(review, expense, reviewer);
        itemReview.setReviewer(reviewer);
        itemReview.setStatus(ExpenseReviewStatus.NEEDS_INFO);
        itemReview.setComment(comment);
        itemReview.setRequiresDocumentFix(true);
        itemReview.setReviewedAt(Instant.now());

        return ExpenseReviewMapper.toResponse(repository.save(itemReview));
    }

    /**
     * Sinaliza (flag) um item de despesa para indicar ponto de atenção sem rejeitá-lo imediatamente.
     * Atualiza o status do item para FLAGGED, mantendo-o disponível para análise posterior.
     *
     * @param reviewId      ID do ciclo de revisão
     * @param expenseId     ID da despesa a ser sinalizada
     * @param comment       descrição do ponto de atenção identificado
     * @param reviewerEmail e-mail do revisor autenticado
     * @return dados atualizados da revisão do item
     * @throws NotFoundException se o ciclo, a despesa ou o revisor não forem encontrados
     * @throws ConflictException se a despesa não pertencer à accountability em revisão
     */
    @Transactional
    public ExpenseReviewResponse flagItem(UUID reviewId, UUID expenseId, String comment, String reviewerEmail) {

        AccountabilityReviewEntity review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new NotFoundException("Review not found"));

        ExpenseEntity expense = expenseRepository.findById(expenseId)
                .orElseThrow(() -> new NotFoundException("Expense not found"));

        validateExpenseBelongsToReview(expense, review);

        UserEntity reviewer = userRepository.findByEmail(reviewerEmail)
                .orElseThrow(() -> new NotFoundException("Reviewer not found"));

        ExpenseReviewEntity itemReview = getOrCreateItemReview(review, expense, reviewer);
        itemReview.setReviewer(reviewer);
        itemReview.setStatus(ExpenseReviewStatus.FLAGGED);
        itemReview.setComment(comment);
        itemReview.setRequiresDocumentFix(false);
        itemReview.setReviewedAt(Instant.now());

        return ExpenseReviewMapper.toResponse(repository.save(itemReview));
    }

    private ExpenseReviewEntity getOrCreateItemReview(
            AccountabilityReviewEntity review,
            ExpenseEntity expense,
            UserEntity reviewer
    ) {
        return repository.findByReviewIdAndExpenseId(review.getId(), expense.getId())
                .orElseGet(() -> ExpenseReviewEntity.builder()
                        .review(review)
                        .expense(expense)
                        .reviewer(reviewer)
                        .status(ExpenseReviewStatus.PENDING)
                        .build());
    }

    private void validateExpenseBelongsToReview(ExpenseEntity expense, AccountabilityReviewEntity review) {
        if (!expense.getAccountability().getId().equals(review.getAccountability().getId())) {
            throw new ConflictException("Expense does not belong to the accountability under review");
        }
    }
}
