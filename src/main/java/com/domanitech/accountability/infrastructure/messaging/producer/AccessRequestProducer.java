package com.domanitech.accountability.infrastructure.messaging.producer;

import com.domanitech.accountability.infrastructure.messaging.event.AccessRequestApprovedEvent;
import com.domanitech.accountability.infrastructure.messaging.event.AccessRequestRejectedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import com.domanitech.accountability.infrastructure.messaging.config.RabbitMQConfig;

/**
 * Produtor RabbitMQ responsável por publicar eventos do ciclo de vida de solicitações de acesso
 * (criação, aprovação e rejeição) nas filas correspondentes para processamento assíncrono.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AccessRequestProducer {

    private final RabbitTemplate rabbitTemplate;

    public void publishAccessRequestCreated(Object event) {

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EXCHANGE,
                RabbitMQConfig.ACCESS_REQUEST_ROUTING_KEY,
                event
        );
    }

    public void publishAccessApproved(AccessRequestApprovedEvent event) {

        log.info("Publishing AccessRequestApprovedEvent {}", event);

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EXCHANGE,
                RabbitMQConfig.ACCESS_APPROVED_ROUTING_KEY,
                event
        );
    }

    public void publishAccessRejected(AccessRequestRejectedEvent event) {

        log.info("Publishing AccessRequestRejectedEvent {}", event);

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EXCHANGE,
                RabbitMQConfig.ACCESS_REJECTED_ROUTING_KEY,
                event
        );
    }
}