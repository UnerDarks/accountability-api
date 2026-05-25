package com.domanitech.accountability.modules.reviews.verification.service;

import com.domanitech.accountability.modules.accountabilities.documents.file.entity.AccountabilityDocumentEntity;
import com.domanitech.accountability.modules.accountabilities.documents.file.repository.AccountabilityDocumentRepository;
import com.domanitech.accountability.modules.identity.user.entity.UserEntity;
import com.domanitech.accountability.modules.identity.user.repository.UserRepository;
import com.domanitech.accountability.modules.reviews.accountability.entity.AccountabilityReviewEntity;
import com.domanitech.accountability.modules.reviews.accountability.repository.AccountabilityReviewRepository;
import com.domanitech.accountability.modules.reviews.verification.entity.DocumentVerificationEntity;
import com.domanitech.accountability.modules.reviews.verification.repository.DocumentVerificationRepository;
import com.domanitech.accountability.modules.reviews.verification.response.DocumentVerificationResponse;
import com.domanitech.accountability.modules.reviews.verification.response.DocumentVerificationResponse.VerifiedByUser;
import com.domanitech.accountability.shared.exception.http.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Serviço responsável pelo controle de verificação de documentos dentro de um ciclo de revisão.
 * Permite marcar e desmarcar documentos como verificados, garantindo idempotência na marcação,
 * e listar os IDs de documentos já verificados em um ciclo.
 */
@Service
@RequiredArgsConstructor
public class DocumentVerificationService {

    private final DocumentVerificationRepository verificationRepository;
    private final AccountabilityDocumentRepository documentRepository;
    private final AccountabilityReviewRepository reviewRepository;
    private final UserRepository userRepository;

    // ── Listar IDs verificados ────────────────────────────────────────────────

    /**
     * Retorna apenas os IDs dos documentos verificados em um ciclo.
     * Formato leve — evita serializar entidades completas para o frontend.
     */
    @Transactional(readOnly = true)
    public List<UUID> getVerifiedDocumentIds(UUID reviewId) {
        if (!reviewRepository.existsById(reviewId))
            throw new NotFoundException("Ciclo de revisão não encontrado: " + reviewId);
        return verificationRepository.findDocumentIdsByReviewId(reviewId);
    }

    // ── Marcar como verificado (idempotente) ──────────────────────────────────

    /**
     * Marca um documento como verificado dentro de um ciclo de revisão (operação idempotente).
     * Se o documento já foi verificado neste ciclo, retorna o registro existente sem duplicar.
     *
     * @param reviewId      ID do ciclo de revisão
     * @param documentId    ID do documento a ser marcado como verificado
     * @param verifierEmail e-mail do usuário que está realizando a verificação
     * @return dados da verificação criada ou já existente
     * @throws NotFoundException se o ciclo, o documento ou o usuário não forem encontrados
     */
    @Transactional
    public DocumentVerificationResponse markVerified(UUID reviewId, UUID documentId, String verifierEmail) {
        // Verifica se já existe — se sim, retorna sem duplicar
        Optional<DocumentVerificationEntity> existing =
                verificationRepository.findByReviewIdAndDocumentId(reviewId, documentId);
        if (existing.isPresent()) return toResponse(existing.get());

        AccountabilityReviewEntity review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new NotFoundException("Ciclo de revisão não encontrado: " + reviewId));

        AccountabilityDocumentEntity document = documentRepository.findById(documentId)
                .orElseThrow(() -> new NotFoundException("Documento não encontrado: " + documentId));

        UserEntity verifier = userRepository.findByEmail(verifierEmail)
                .orElseThrow(() -> new NotFoundException("Usuário não encontrado: " + verifierEmail));

        DocumentVerificationEntity entity = DocumentVerificationEntity.builder()
                .review(review)
                .document(document)
                .verifiedBy(verifier)
                .build();

        return toResponse(verificationRepository.save(entity));
    }

    // ── Desmarcar (remove verificação) ────────────────────────────────────────

    /**
     * Remove a verificação de um documento em um ciclo de revisão.
     *
     * @param reviewId   ID do ciclo de revisão
     * @param documentId ID do documento cuja verificação deve ser removida
     * @throws NotFoundException se não existir verificação para o par ciclo/documento informado
     */
    @Transactional
    public void unmarkVerified(UUID reviewId, UUID documentId) {
        if (!verificationRepository.existsByReviewIdAndDocumentId(reviewId, documentId))
            throw new NotFoundException("Verificação não encontrada para este documento/ciclo");
        verificationRepository.deleteByReviewIdAndDocumentId(reviewId, documentId);
    }

    // ── Mapper ────────────────────────────────────────────────────────────────

    private DocumentVerificationResponse toResponse(DocumentVerificationEntity v) {
        return new DocumentVerificationResponse(
                v.getId(),
                v.getReview().getId(),
                v.getDocument().getId(),
                v.getDocument().getFileName(),
                new VerifiedByUser(
                        v.getVerifiedBy().getId(),
                        v.getVerifiedBy().getUsername(),
                        v.getVerifiedBy().getEmail()
                ),
                v.getVerifiedAt()
        );
    }
}
