package com.domanitech.accountability.modules.reviews.review.service;

import com.domanitech.accountability.modules.expense.item.repository.ExpenseRepository;
import com.domanitech.accountability.modules.reviews.accountability.entity.AccountabilityReviewEntity;
import com.domanitech.accountability.modules.reviews.accountability.repository.AccountabilityReviewRepository;
import com.domanitech.accountability.modules.reviews.expense.enums.ExpenseReviewStatus;
import com.domanitech.accountability.modules.reviews.expense.repository.ExpenseReviewRepository;
import com.domanitech.accountability.modules.reviews.review.mapper.ReviewMapper;
import com.domanitech.accountability.modules.reviews.review.response.ReviewProgressResponse;
import com.domanitech.accountability.modules.reviews.review.response.ReviewResponse;
import com.domanitech.accountability.shared.exception.http.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

/**
 * Serviço de consulta de ciclos de revisão e seu progresso.
 * Centraliza as operações de leitura (listagem geral, busca por ID e cálculo de progresso)
 * sem realizar nenhuma mutação de estado.
 */
@Service
@RequiredArgsConstructor
public class ReviewQueryService {

    private final AccountabilityReviewRepository reviewRepository;
    private final ExpenseReviewRepository expenseReviewRepository;
    private final ExpenseRepository expenseRepository;

    /**
     * Retorna todos os ciclos de revisão cadastrados no sistema.
     *
     * @return lista com todos os ciclos de revisão
     */
    public List<ReviewResponse> getReviews() {
        return reviewRepository.findAll()
                .stream()
                .map(ReviewMapper::toResponse)
                .toList();
    }

    /**
     * Busca um ciclo de revisão específico pelo seu identificador.
     *
     * @param reviewId ID do ciclo de revisão
     * @return dados do ciclo de revisão encontrado
     * @throws NotFoundException se nenhum ciclo de revisão for encontrado com o ID informado
     */
    public ReviewResponse getReview(UUID reviewId) {
        AccountabilityReviewEntity review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new NotFoundException("Review not found"));
        return ReviewMapper.toResponse(review);
    }

    /**
     * Calcula o progresso da revisão de itens de despesa de um ciclo específico.
     * Retorna a contagem de despesas por status (aprovadas, rejeitadas, com necessidade de informação,
     * sinalizadas e pendentes), em relação ao total de despesas da accountability.
     *
     * @param reviewId ID do ciclo de revisão
     * @return resumo do progresso com contagens por status de item
     * @throws NotFoundException se o ciclo de revisão não for encontrado
     */
    public ReviewProgressResponse getProgress(UUID reviewId) {

        AccountabilityReviewEntity review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new NotFoundException("Review not found"));

        int total = (int) expenseRepository.countByAccountabilityId(
                review.getAccountability().getId()
        );

        int approved = expenseReviewRepository.countByReviewIdAndStatus(reviewId, ExpenseReviewStatus.APPROVED);
        int rejected = expenseReviewRepository.countByReviewIdAndStatus(reviewId, ExpenseReviewStatus.REJECTED);
        int needsInfo = expenseReviewRepository.countByReviewIdAndStatus(reviewId, ExpenseReviewStatus.NEEDS_INFO);
        int flagged   = expenseReviewRepository.countByReviewIdAndStatus(reviewId, ExpenseReviewStatus.FLAGGED);
        int pending   = total - (approved + rejected + needsInfo + flagged);

        return new ReviewProgressResponse(total, approved, rejected, needsInfo, flagged, pending);
    }
}
