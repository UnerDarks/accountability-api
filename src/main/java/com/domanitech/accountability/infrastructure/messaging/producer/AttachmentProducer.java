package com.domanitech.accountability.infrastructure.messaging.producer;

import com.domanitech.accountability.infrastructure.messaging.config.RabbitMQConfig;
import com.domanitech.accountability.infrastructure.messaging.event.AttachmentUploadedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

/**
 * Produtor RabbitMQ responsável por publicar eventos de upload de anexos de despesa
 * na fila de OCR para processamento assíncrono.
 */
@Service
@RequiredArgsConstructor
public class AttachmentProducer {

    private final RabbitTemplate template;


    public void send(AttachmentUploadedEvent event){
        template.convertAndSend(
                RabbitMQConfig.EXCHANGE,
                RabbitMQConfig.OCR_ROUTING_KEY,
                event
        );
    }
}
