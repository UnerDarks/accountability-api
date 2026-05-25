package com.domanitech.accountability.modules.accountabilities.documents.file.service;

import com.domanitech.accountability.modules.accountabilities.documents.file.entity.AccountabilityDocumentEntity;
import com.domanitech.accountability.modules.accountabilities.documents.file.entity.DocumentFlagEntity;
import com.domanitech.accountability.modules.accountabilities.documents.file.enums.DocumentFlagSource;
import com.domanitech.accountability.modules.accountabilities.documents.file.enums.DocumentFlagStatus;
import com.domanitech.accountability.modules.accountabilities.documents.file.repository.AccountabilityDocumentRepository;
import com.domanitech.accountability.modules.accountabilities.documents.file.repository.DocumentFlagRepository;
import com.domanitech.accountability.modules.accountabilities.documents.file.request.AddDocumentFlagRequest;
import com.domanitech.accountability.modules.accountabilities.documents.file.request.ResolveDocumentFlagRequest;
import com.domanitech.accountability.modules.accountabilities.documents.file.response.DocumentFlagResponse;
import com.domanitech.accountability.modules.accountabilities.documents.file.response.DocumentFlagResponse.FlagUserSummary;
import com.domanitech.accountability.modules.identity.user.entity.UserEntity;
import com.domanitech.accountability.modules.identity.user.repository.UserRepository;
import com.domanitech.accountability.shared.exception.http.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Serviço responsável pelo gerenciamento de flags (sinalizações) em documentos de accountability.
 * Permite adicionar, resolver, ignorar e remover flags criadas manualmente por revisores,
 * cada uma com tipo, severidade e nota opcional.
 */
@Service
@RequiredArgsConstructor
public class DocumentFlagService {

    private final DocumentFlagRepository flagRepository;
    private final AccountabilityDocumentRepository documentRepository;
    private final UserRepository userRepository;

    // ── Listar flags de um documento ──────────────────────────────────────────

    /**
     * Retorna todas as flags de um documento em ordem cronológica crescente.
     *
     * @param documentId identificador UUID do documento
     * @return lista de flags do documento ordenadas pela data de criação
     */
    public List<DocumentFlagResponse> findByDocumentId(UUID documentId) {
        return flagRepository.findByDocumentIdOrderByCreatedAtAsc(documentId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // ── Adicionar flag (sempre source=USER, status=OPEN) ──────────────────────

    /**
     * Adiciona uma flag de sinalização a um documento. A flag é sempre criada com
     * source {@code USER} e status {@code OPEN}.
     *
     * @param documentId    identificador UUID do documento a ser sinalizado
     * @param req           dados da flag (tipo, severidade e nota opcional)
     * @param reviewerEmail e-mail do revisor que está criando a flag
     * @return representação da flag recém-criada
     * @throws NotFoundException se o documento ou o usuário revisor não forem encontrados
     */
    @Transactional
    public DocumentFlagResponse add(UUID documentId, AddDocumentFlagRequest req, String reviewerEmail) {
        AccountabilityDocumentEntity document = documentRepository.findById(documentId)
                .orElseThrow(() -> new NotFoundException("Documento não encontrado: " + documentId));

        UserEntity reviewer = userRepository.findByEmail(reviewerEmail)
                .orElseThrow(() -> new NotFoundException("Usuário não encontrado: " + reviewerEmail));

        DocumentFlagEntity flag = DocumentFlagEntity.builder()
                .document(document)
                .flagType(req.flagType())
                .flagStatus(DocumentFlagStatus.OPEN)
                .source(DocumentFlagSource.USER)
                .serverty(req.serverty())
                .note(req.note())
                .metadata(req.metadata())
                .flaggedBy(reviewer)
                .build();

        return toResponse(flagRepository.save(flag));
    }

    // ── Resolver flag ─────────────────────────────────────────────────────────

    /**
     * Resolve uma flag existente, registrando o usuário responsável, o timestamp e a resolução informada.
     *
     * @param documentId    identificador UUID do documento
     * @param flagId        identificador UUID da flag a ser resolvida
     * @param req           dados da resolução (texto explicativo)
     * @param reviewerEmail e-mail do usuário que está resolvendo a flag
     * @return representação atualizada da flag com status {@code RESOLVED}
     * @throws NotFoundException se a flag ou o usuário não forem encontrados, ou se a flag não pertencer ao documento
     */
    @Transactional
    public DocumentFlagResponse resolve(UUID documentId, UUID flagId,
                                        ResolveDocumentFlagRequest req, String reviewerEmail) {
        DocumentFlagEntity flag = getAndValidate(documentId, flagId);

        UserEntity resolver = userRepository.findByEmail(reviewerEmail)
                .orElseThrow(() -> new NotFoundException("Usuário não encontrado: " + reviewerEmail));

        flag.setFlagStatus(DocumentFlagStatus.RESOLVED);
        flag.setResolvedAt(Instant.now());
        flag.setResolvedBy(resolver);
        flag.setResolution(req.resolution());

        return toResponse(flagRepository.save(flag));
    }

    // ── Ignorar flag ──────────────────────────────────────────────────────────

    /**
     * Marca uma flag como ignorada, sem fornecer uma resolução formal.
     *
     * @param documentId    identificador UUID do documento
     * @param flagId        identificador UUID da flag a ser ignorada
     * @param reviewerEmail e-mail do usuário responsável pela ação
     * @return representação atualizada da flag com status {@code IGNORED}
     * @throws NotFoundException se a flag ou o usuário não forem encontrados, ou se a flag não pertencer ao documento
     */
    @Transactional
    public DocumentFlagResponse ignore(UUID documentId, UUID flagId, String reviewerEmail) {
        DocumentFlagEntity flag = getAndValidate(documentId, flagId);

        UserEntity resolver = userRepository.findByEmail(reviewerEmail)
                .orElseThrow(() -> new NotFoundException("Usuário não encontrado: " + reviewerEmail));

        flag.setFlagStatus(DocumentFlagStatus.IGNORED);
        flag.setResolvedAt(Instant.now());
        flag.setResolvedBy(resolver);

        return toResponse(flagRepository.save(flag));
    }

    // ── Remover flag ──────────────────────────────────────────────────────────

    /**
     * Remove permanentemente uma flag de um documento.
     *
     * @param documentId identificador UUID do documento
     * @param flagId     identificador UUID da flag a ser removida
     * @throws NotFoundException se a flag não for encontrada ou não pertencer ao documento informado
     */
    @Transactional
    public void delete(UUID documentId, UUID flagId) {
        DocumentFlagEntity flag = getAndValidate(documentId, flagId);
        flagRepository.delete(flag);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private DocumentFlagEntity getAndValidate(UUID documentId, UUID flagId) {
        DocumentFlagEntity flag = flagRepository.findById(flagId)
                .orElseThrow(() -> new NotFoundException("Flag não encontrada: " + flagId));

        if (!flag.getDocument().getId().equals(documentId)) {
            throw new NotFoundException("Flag não pertence ao documento informado");
        }

        return flag;
    }

    private FlagUserSummary toUserSummary(UserEntity user) {
        if (user == null) return null;
        return new FlagUserSummary(user.getId(), user.getUsername(), user.getEmail());
    }

    private DocumentFlagResponse toResponse(DocumentFlagEntity e) {
        return new DocumentFlagResponse(
                e.getId(),
                e.getDocument().getId(),
                e.getFlagType(),
                e.getFlagStatus(),
                e.getSource(),
                e.getServerty(),
                e.getNote(),
                e.getMetadata(),
                toUserSummary(e.getFlaggedBy()),
                e.isResolved(),
                e.getResolvedAt(),
                toUserSummary(e.getResolvedBy()),
                e.getResolution(),
                e.getCreatedAt()
        );
    }
}
