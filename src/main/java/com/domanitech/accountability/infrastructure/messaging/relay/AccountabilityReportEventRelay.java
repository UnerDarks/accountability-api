package com.domanitech.accountability.infrastructure.messaging.relay;

import com.domanitech.accountability.infrastructure.messaging.event.AccountabilityReportUploadedEvent;
import com.domanitech.accountability.infrastructure.messaging.producer.AccountabilityReportProducer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Relay que encaminha o evento de relatório ao RabbitMQ somente após
 * o commit da transação que persistiu o relatório na AccountabilityEntity.
 *
 * Garante que AccountabilityReportConsumer consiga carregar a entidade
 * pelo ID sem NotFoundException por race condition.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AccountabilityReportEventRelay {

    private final AccountabilityReportProducer producer;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onReportUploaded(AccountabilityReportUploadedEvent event) {
        log.debug("Transação commitada — enviando relatório de {} para fila de processamento",
                event.accountabilityId());
        producer.send(event);
    }
}
