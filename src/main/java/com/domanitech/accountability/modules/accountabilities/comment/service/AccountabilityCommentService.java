package com.domanitech.accountability.modules.accountabilities.comment.service;

import com.domanitech.accountability.modules.accountabilities.comment.entity.AccountabilityCommentEntity;
import com.domanitech.accountability.modules.accountabilities.comment.repository.AccountabilityCommentRepository;
import com.domanitech.accountability.modules.accountabilities.comment.request.AddCommentRequest;
import com.domanitech.accountability.modules.accountabilities.comment.response.AccountabilityCommentResponse;
import com.domanitech.accountability.modules.accountabilities.core.entity.AccountabilityEntity;
import com.domanitech.accountability.modules.accountabilities.core.repository.AccountabilityRepository;
import com.domanitech.accountability.modules.identity.user.entity.UserEntity;
import com.domanitech.accountability.modules.identity.user.repository.UserRepository;
import com.domanitech.accountability.shared.exception.http.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Serviço responsável pelo gerenciamento de comentários em prestações de contas.
 * Permite adicionar comentários e listar os já existentes de forma cronológica.
 */
@Service
@RequiredArgsConstructor
public class AccountabilityCommentService {

    private final AccountabilityCommentRepository commentRepository;
    private final AccountabilityRepository accountabilityRepository;
    private final UserRepository userRepository;

    // ── Add ───────────────────────────────────────────────────────────────────

    /**
     * Adiciona um novo comentário a uma accountability.
     *
     * @param accountabilityId identificador UUID da accountability a ser comentada
     * @param request          dados do comentário, incluindo o conteúdo textual
     * @param userEmail        e-mail do usuário autor do comentário
     * @return representação do comentário recém-criado
     * @throws NotFoundException se a accountability ou o usuário não forem encontrados
     */
    @Transactional
    public AccountabilityCommentResponse add(
            UUID accountabilityId,
            AddCommentRequest request,
            String userEmail
    ) {
        AccountabilityEntity accountability = accountabilityRepository.findById(accountabilityId)
                .orElseThrow(() -> new NotFoundException(
                        "Accountability %s not found".formatted(accountabilityId)));

        UserEntity author = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new NotFoundException("User not found"));

        AccountabilityCommentEntity comment = AccountabilityCommentEntity.builder()
                .accountability(accountability)
                .authorId(author.getId())
                .authorName(author.getUsername())
                .authorRole("Usuário")
                .content(request.content())
                .build();

        AccountabilityCommentEntity saved = commentRepository.save(comment);
        return toResponse(saved);
    }

    // ── List ──────────────────────────────────────────────────────────────────

    /**
     * Retorna todos os comentários de uma accountability em ordem cronológica crescente.
     *
     * @param accountabilityId identificador UUID da accountability
     * @return lista de comentários ordenados pela data de criação
     */
    @Transactional(readOnly = true)
    public List<AccountabilityCommentResponse> findByAccountabilityId(UUID accountabilityId) {
        return commentRepository
                .findByAccountabilityIdOrderByCreatedAtAsc(accountabilityId)
                .stream()
                .map(AccountabilityCommentService::toResponse)
                .toList();
    }

    // ── Mapper ────────────────────────────────────────────────────────────────

    private static AccountabilityCommentResponse toResponse(AccountabilityCommentEntity e) {
        return AccountabilityCommentResponse.builder()
                .id(e.getId())
                .authorId(e.getAuthorId())
                .authorName(e.getAuthorName())
                .authorRole(e.getAuthorRole())
                .content(e.getContent())
                .createdAt(e.getCreatedAt())
                .build();
    }
}
