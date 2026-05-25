package com.domanitech.accountability.infrastructure.messaging.producer;

import com.domanitech.accountability.infrastructure.messaging.config.RabbitMQConfig;
import com.domanitech.accountability.infrastructure.messaging.event.AccountabilityReportUploadedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

/**
 * Produtor RabbitMQ responsável por publicar eventos de upload de relatório Excel de prestação
 * de contas na fila de processamento para extração assíncrona das linhas via Apache POI.
 */
@Service
@RequiredArgsConstructor
public class AccountabilityReportProducer {

    private final RabbitTemplate template;

    public void send(AccountabilityReportUploadedEvent event) {
        template.convertAndSend(
                RabbitMQConfig.EXCHANGE,
                RabbitMQConfig.ACCOUNTABILITY_REPORT_ROUTING_KEY,
                event
        );
    }
}
