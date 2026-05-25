package com.domanitech.accountability.modules.reviews.note.service;

import com.domanitech.accountability.modules.identity.user.entity.UserEntity;
import com.domanitech.accountability.modules.identity.user.repository.UserRepository;
import com.domanitech.accountability.modules.reviews.accountability.entity.AccountabilityReviewEntity;
import com.domanitech.accountability.modules.reviews.accountability.repository.AccountabilityReviewRepository;
import com.domanitech.accountability.modules.reviews.note.entity.ReviewNoteEntity;
import com.domanitech.accountability.modules.reviews.note.repository.ReviewNoteRepository;
import com.domanitech.accountability.modules.reviews.note.request.AddReviewNoteRequest;
import com.domanitech.accountability.modules.reviews.note.response.ReviewNoteResponse;
import com.domanitech.accountability.modules.reviews.note.response.ReviewNoteResponse.AuthorSummary;
import com.domanitech.accountability.shared.exception.http.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Serviço responsável pelo gerenciamento de anotações (notas internas) vinculadas a um ciclo de revisão.
 * Permite listar, adicionar e excluir anotações feitas por revisores durante o processo de análise.
 */
@Service
@RequiredArgsConstructor
public class ReviewNoteService {

    private final ReviewNoteRepository noteRepository;
    private final AccountabilityReviewRepository reviewRepository;
    private final UserRepository userRepository;

    // ── Listar ───────────────────────────────────────────────────────────────

    /**
     * Lista todas as anotações de um ciclo de revisão, ordenadas cronologicamente.
     *
     * @param reviewId ID do ciclo de revisão
     * @return lista de anotações ordenadas por data de criação ascendente
     * @throws NotFoundException se o ciclo de revisão não for encontrado
     */
    @Transactional(readOnly = true)
    public List<ReviewNoteResponse> getNotes(UUID reviewId) {
        if (!reviewRepository.existsById(reviewId))
            throw new NotFoundException("Ciclo de revisão não encontrado: " + reviewId);

        return noteRepository.findByReviewIdOrderByCreatedAtAsc(reviewId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // ── Adicionar ─────────────────────────────────────────────────────────────

    /**
     * Adiciona uma nova anotação ao ciclo de revisão informado.
     *
     * @param reviewId    ID do ciclo de revisão ao qual a nota será associada
     * @param request     dados da anotação a ser criada (conteúdo)
     * @param authorEmail e-mail do usuário que está adicionando a nota
     * @return dados da anotação criada
     * @throws NotFoundException se o ciclo de revisão ou o usuário não forem encontrados
     */
    @Transactional
    public ReviewNoteResponse addNote(UUID reviewId, AddReviewNoteRequest request, String authorEmail) {
        AccountabilityReviewEntity review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new NotFoundException("Ciclo de revisão não encontrado: " + reviewId));

        UserEntity author = userRepository.findByEmail(authorEmail)
                .orElseThrow(() -> new NotFoundException("Usuário não encontrado: " + authorEmail));

        ReviewNoteEntity note = ReviewNoteEntity.builder()
                .review(review)
                .author(author)
                .content(request.content())
                .build();

        return toResponse(noteRepository.save(note));
    }

    // ── Excluir ───────────────────────────────────────────────────────────────

    /**
     * Remove uma anotação de um ciclo de revisão.
     * Verifica se a nota pertence ao ciclo informado antes de excluí-la.
     *
     * @param reviewId ID do ciclo de revisão ao qual a nota deve pertencer
     * @param noteId   ID da anotação a ser excluída
     * @throws NotFoundException        se a anotação não for encontrada
     * @throws IllegalArgumentException se a anotação não pertencer ao ciclo informado
     */
    @Transactional
    public void deleteNote(UUID reviewId, UUID noteId) {
        ReviewNoteEntity note = noteRepository.findById(noteId)
                .orElseThrow(() -> new NotFoundException("Anotação não encontrada: " + noteId));

        if (!note.getReview().getId().equals(reviewId))
            throw new IllegalArgumentException("Esta anotação não pertence ao ciclo informado");

        noteRepository.delete(note);
    }

    // ── Mapper ────────────────────────────────────────────────────────────────

    private ReviewNoteResponse toResponse(ReviewNoteEntity note) {
        return new ReviewNoteResponse(
                note.getId(),
                note.getReview().getId(),
                note.getContent(),
                new AuthorSummary(
                        note.getAuthor().getId(),
                        note.getAuthor().getUsername(),
                        note.getAuthor().getEmail()
                ),
                note.getCreatedAt(),
                note.getUpdatedAt()
        );
    }
}
