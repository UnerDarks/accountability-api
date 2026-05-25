package com.domanitech.accountability.infrastructure.messaging.producer;

import com.domanitech.accountability.infrastructure.messaging.config.RabbitMQConfig;
import com.domanitech.accountability.infrastructure.messaging.event.AccountabilityDocumentUploadedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

/**
 * Produtor RabbitMQ responsável por publicar eventos de upload de documentos de accountability
 * na fila de OCR para extração assíncrona de dados via Google Document AI.
 */
@Service
@RequiredArgsConstructor
public class AccountabilityDocumentProducer {

    private final RabbitTemplate template;

    public void send(AccountabilityDocumentUploadedEvent event) {
        template.convertAndSend(
                RabbitMQConfig.EXCHANGE,
                RabbitMQConfig.DOCUMENT_OCR_ROUTING_KEY,
                event
        );
    }
}
