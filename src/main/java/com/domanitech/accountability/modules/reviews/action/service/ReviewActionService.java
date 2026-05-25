package com.domanitech.accountability.modules.reviews.action.service;

import com.domanitech.accountability.modules.accountabilities.core.entity.AccountabilityEntity;
import com.domanitech.accountability.modules.identity.user.entity.UserEntity;
import com.domanitech.accountability.modules.reviews.action.entity.ReviewActionEntity;
import com.domanitech.accountability.modules.reviews.action.enums.ReviewActionType;
import com.domanitech.accountability.modules.reviews.action.mapper.ReviewActionMapper;
import com.domanitech.accountability.modules.reviews.action.repository.ReviewActionRepository;
import com.domanitech.accountability.modules.reviews.action.response.ReviewActionResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Serviço responsável por registrar e consultar as ações realizadas durante o processo de revisão.
 * Funciona como um log de auditoria das operações efetuadas sobre uma prestação de contas.
 */
@Service
@RequiredArgsConstructor
public class ReviewActionService {

    private final ReviewActionRepository repository;

    /**
     * Registra uma ação realizada durante o processo de revisão de uma prestação de contas.
     *
     * @param accountability entidade da prestação de contas sobre a qual a ação foi executada
     * @param actionType     tipo da ação realizada (ex: SENT_TO_REVIEW, ITEM_APPROVED, etc.)
     * @param performedBy    usuário que executou a ação
     * @param comment        comentário opcional associado à ação
     * @param metadata       metadados adicionais em formato JSON (pode ser {@code null})
     */
    @Transactional
    public void log(AccountabilityEntity accountability, ReviewActionType actionType,
                    UserEntity performedBy, String comment, String metadata) {

        ReviewActionEntity action = ReviewActionEntity.builder()
                .accountability(accountability)
                .actionType(actionType)
                .performedBy(performedBy)
                .comment(comment)
                .metadata(metadata)
                .build();

        repository.save(action);
    }

    /**
     * Retorna todas as ações de revisão registradas para uma prestação de contas,
     * ordenadas cronologicamente do mais antigo para o mais recente.
     *
     * @param accountabilityId ID da prestação de contas
     * @return lista de ações de revisão ordenadas por data de criação ascendente
     */
    @Transactional(readOnly = true)
    public List<ReviewActionResponse> getByAccountability(UUID accountabilityId) {
        return repository.findByAccountabilityIdOrderByCreatedAtAsc(accountabilityId)
                .stream()
                .map(ReviewActionMapper::toResponse)
                .toList();
    }
}
