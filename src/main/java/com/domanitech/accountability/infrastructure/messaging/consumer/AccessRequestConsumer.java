package com.domanitech.accountability.infrastructure.messaging.consumer;

import com.domanitech.accountability.infrastructure.messaging.config.RabbitMQConfig;
import com.domanitech.accountability.infrastructure.messaging.event.AccessRequestApprovedEvent;
import com.domanitech.accountability.infrastructure.messaging.event.AccessRequestCreatedEvent;
import com.domanitech.accountability.infrastructure.messaging.event.AccessRequestRejectedEvent;
import com.domanitech.accountability.modules.notification.email.service.EmailService;
import com.domanitech.accountability.modules.notification.enums.NotificationType;
import com.domanitech.accountability.modules.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * Consumidor RabbitMQ responsável por tratar eventos do ciclo de vida de solicitações de acesso.
 * Escuta as filas de criação, aprovação e rejeição, enviando e-mails transacionais e
 * notificações in-app correspondentes a cada evento.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AccessRequestConsumer {

    private final EmailService        emailService;
    private final NotificationService notificationService;

    @RabbitListener(queues = RabbitMQConfig.ACCESS_REQUEST_QUEUE)
    public void handleAccessRequestCreated(AccessRequestCreatedEvent event) {
        log.info("Solicitação de acesso recebida: id={} email={}", event.id(), event.email());

        emailService.sendAccessRequestReceived(event);

        notificationService.createForRole(
            "ADMIN",
            NotificationType.ACCESS_REQUEST_CREATED,
            "Nova solicitação de acesso",
            event.username() + " (" + event.email() + ") solicitou acesso ao sistema.",
            "/admin/users"
        );
    }

    @RabbitListener(queues = RabbitMQConfig.ACCESS_APPROVED_QUEUE)
    public void handleAccessApproved(AccessRequestApprovedEvent event) {
        log.info("Acesso aprovado: id={} email={}", event.id(), event.email());

        emailService.sendPasswordSetupLink(event);

        notificationService.createForEmail(
            event.email(),
            NotificationType.ACCESS_REQUEST_APPROVED,
            "Acesso aprovado!",
            "Sua solicitação foi aprovada. Verifique seu e-mail para definir sua senha.",
            null
        );
    }

    @RabbitListener(queues = RabbitMQConfig.ACCESS_REJECTED_QUEUE)
    public void handleAccessRejected(AccessRequestRejectedEvent event) {
        log.info("Acesso rejeitado: id={} email={}", event.id(), event.email());

        emailService.sendAccessRejected(event);

        notificationService.createForEmail(
            event.email(),
            NotificationType.ACCESS_REQUEST_REJECTED,
            "Solicitação não aprovada",
            "Infelizmente sua solicitação de acesso não foi aprovada neste momento.",
            null
        );
    }
}
