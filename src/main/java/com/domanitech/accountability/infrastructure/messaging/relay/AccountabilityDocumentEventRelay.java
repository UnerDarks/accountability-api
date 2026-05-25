package com.domanitech.accountability.infrastructure.messaging.relay;

import com.domanitech.accountability.infrastructure.messaging.event.AccountabilityDocumentUploadedEvent;
import com.domanitech.accountability.infrastructure.messaging.producer.AccountabilityDocumentProducer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Relay responsável por encaminhar o evento de documento ao RabbitMQ
 * SOMENTE após o commit da transação que persistiu o documento.
 *
 * Problema resolvido: o consumer tentava fazer findById() antes da transação
 * commitar, recebendo um NotFoundException mesmo com o registro já salvo.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AccountabilityDocumentEventRelay {

    private final AccountabilityDocumentProducer producer;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onDocumentUploaded(AccountabilityDocumentUploadedEvent event) {
        log.debug("Transação commitada — enviando documento {} para fila OCR", event.documentId());
        producer.send(event);
    }
}
