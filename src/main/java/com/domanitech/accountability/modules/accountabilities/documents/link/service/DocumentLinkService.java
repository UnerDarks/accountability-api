package com.domanitech.accountability.modules.accountabilities.documents.link.service;

import com.domanitech.accountability.modules.accountabilities.documents.file.entity.AccountabilityDocumentEntity;
import com.domanitech.accountability.modules.accountabilities.documents.file.entity.AccountabilityDocumentOcrDetailsEntity;
import com.domanitech.accountability.modules.accountabilities.documents.file.enums.AccountabilityDocumentType;
import com.domanitech.accountability.modules.accountabilities.documents.file.repository.AccountabilityDocumentRepository;
import com.domanitech.accountability.modules.accountabilities.documents.link.entity.DocumentLinkEntity;
import com.domanitech.accountability.modules.accountabilities.documents.link.repository.DocumentLinkRepository;
import com.domanitech.accountability.modules.accountabilities.documents.link.request.DocumentLinkRequest;
import com.domanitech.accountability.modules.accountabilities.documents.link.response.DocumentLinkResponse;
import com.domanitech.accountability.modules.identity.user.repository.UserRepository;
import com.domanitech.accountability.shared.exception.http.ConflictException;
import com.domanitech.accountability.shared.exception.http.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Serviço responsável pelo gerenciamento de vínculos entre notas fiscais e comprovantes
 * de pagamento dentro de uma accountability, permitindo rastrear quais documentos se referem
 * ao mesmo evento financeiro.
 */
@Service
@RequiredArgsConstructor
public class DocumentLinkService {

    private final DocumentLinkRepository linkRepository;
    private final AccountabilityDocumentRepository documentRepository;
    private final UserRepository userRepository;

    /**
     * Cria um vínculo entre uma nota fiscal e um comprovante de pagamento.
     * Valida que os documentos existem, possuem os tipos corretos e que o vínculo ainda não existe.
     *
     * @param accountabilityId identificador UUID da accountability
     * @param request          dados do vínculo (IDs da nota fiscal e do comprovante, nota opcional)
     * @param userEmail        e-mail do usuário que está criando o vínculo
     * @return representação do vínculo criado
     * @throws NotFoundException      se algum dos documentos ou o usuário não forem encontrados
     * @throws IllegalArgumentException se os documentos não forem dos tipos esperados
     * @throws ConflictException       se o vínculo já existir entre esses dois documentos
     */
    @Transactional
    public DocumentLinkResponse link(UUID accountabilityId, DocumentLinkRequest request, String userEmail) {

        AccountabilityDocumentEntity nf = documentRepository.findById(request.notaFiscalId())
                .orElseThrow(() -> new NotFoundException("Nota fiscal não encontrada: " + request.notaFiscalId()));

        AccountabilityDocumentEntity receipt = documentRepository.findById(request.receiptId())
                .orElseThrow(() -> new NotFoundException("Comprovante não encontrado: " + request.receiptId()));

        if (nf.getDocumentType() != AccountabilityDocumentType.NOTA_FISCAL) {
            throw new IllegalArgumentException("O documento " + request.notaFiscalId() + " não é uma Nota Fiscal");
        }
        if (receipt.getDocumentType() != AccountabilityDocumentType.RECEIPT) {
            throw new IllegalArgumentException("O documento " + request.receiptId() + " não é um Comprovante");
        }

        if (linkRepository.existsByNotaFiscalIdAndReceiptId(request.notaFiscalId(), request.receiptId())) {
            throw new ConflictException("Vínculo já existe entre esses dois documentos");
        }

        UUID userId = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new NotFoundException("Usuário não encontrado")).getId();

        DocumentLinkEntity saved = linkRepository.save(
                DocumentLinkEntity.builder()
                        .accountabilityId(accountabilityId)
                        .notaFiscal(nf)
                        .receipt(receipt)
                        .note(request.note())
                        .createdBy(userId)
                        .build()
        );

        return toResponse(saved);
    }

    /**
     * Remove um vínculo entre nota fiscal e comprovante de uma accountability.
     *
     * @param accountabilityId identificador UUID da accountability à qual o vínculo pertence
     * @param linkId           identificador UUID do vínculo a ser removido
     * @throws NotFoundException se o vínculo não for encontrado ou não pertencer à accountability informada
     */
    @Transactional
    public void unlink(UUID accountabilityId, UUID linkId) {
        DocumentLinkEntity link = linkRepository.findById(linkId)
                .orElseThrow(() -> new NotFoundException("Vínculo não encontrado: " + linkId));

        if (!link.getAccountabilityId().equals(accountabilityId)) {
            throw new NotFoundException("Vínculo não pertence a esta prestação");
        }

        linkRepository.delete(link);
    }

    /**
     * Retorna todos os vínculos NF ↔ Comprovante de uma accountability.
     *
     * @param accountabilityId identificador UUID da accountability
     * @return lista de vínculos com os resumos de ambos os documentos
     */
    @Transactional(readOnly = true)
    public List<DocumentLinkResponse> findByAccountabilityId(UUID accountabilityId) {
        return linkRepository.findByAccountabilityId(accountabilityId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // ── mappers ──────────────────────────────────────────────────────────────

    private DocumentLinkResponse toResponse(DocumentLinkEntity link) {
        return new DocumentLinkResponse(
                link.getId(),
                toSummary(link.getNotaFiscal()),
                toSummary(link.getReceipt()),
                link.getNote(),
                link.getCreatedBy(),
                link.getCreatedAt()
        );
    }

    private DocumentLinkResponse.DocumentSummary toSummary(AccountabilityDocumentEntity doc) {
        AccountabilityDocumentOcrDetailsEntity ocr = doc.getOcrDetails();
        String documentNumber = ocr != null ? ocr.getDocumentNumber() : null;
        BigDecimal amount = null;
        if (ocr != null) {
            amount = ocr.getNetAmount() != null ? ocr.getNetAmount() : ocr.getTotalAmount();
        }
        return new DocumentLinkResponse.DocumentSummary(
                doc.getId(),
                doc.getFileName(),
                doc.getFolder().getName(),
                documentNumber,
                amount
        );
    }
}
