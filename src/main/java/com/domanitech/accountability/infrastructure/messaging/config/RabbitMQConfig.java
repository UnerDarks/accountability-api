package com.domanitech.accountability.infrastructure.messaging.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuração central do RabbitMQ: declara o exchange principal, as filas de trabalho e
 * as Dead Letter Queues (DLQ) de cada evento, configura o serializador JSON e
 * exporta o {@link RabbitTemplate} e o {@link SimpleRabbitListenerContainerFactory}.
 */
@Configuration
public class RabbitMQConfig {

    // Exchange
    public static final String EXCHANGE = "accountability.exchange";


    public static final String ACCESS_REQUEST_QUEUE = "iam.access-request.created.queue";
    public static final String ACCESS_REQUEST_ROUTING_KEY = "iam.access-request.created";
    public static final String ACCESS_REQUEST_DLQ = "iam.access-request.created.dlq";
    public static final String ACCESS_REQUEST_DLQ_ROUTING_KEY = "iam.access-request.created.dlq";
    public static final String ACCESS_APPROVED_QUEUE = "iam.access-request.approved.queue";
    public static final String ACCESS_APPROVED_ROUTING_KEY = "iam.access-request.approved";
    public static final String ACCESS_APPROVED_DLQ = "iam.access-request.approved.dlq";
    public static final String ACCESS_APPROVED_DLQ_ROUTING_KEY = "iam.access-request.approved.dlq";
    public static final String ACCESS_REJECTED_QUEUE = "iam.access-request.rejected.queue";
    public static final String ACCESS_REJECTED_ROUTING_KEY = "iam.access-request.rejected";
    public static final String ACCESS_REJECTED_DLQ = "iam.access-request.rejected.dlq";
    public static final String ACCESS_REJECTED_DLQ_ROUTING_KEY = "iam.access-request.rejected.dlq";


    public static final String OCR_QUEUE = "attachment.ocr.requested.queue";
    public static final String OCR_ROUTING_KEY = "attachment.ocr.requested";
    public static final String OCR_DLQ = "attachment.ocr.requested.dlq";
    public static final String OCR_DLQ_ROUTING_KEY = "attachment.ocr.requested.dlq";

    public static final String ACCOUNTABILITY_REPORT_QUEUE = "accountability.report.uploaded.queue";
    public static final String ACCOUNTABILITY_REPORT_ROUTING_KEY = "accountability.report.uploaded";
    public static final String ACCOUNTABILITY_REPORT_DLQ = "accountability.report.uploaded.dlq";
    public static final String ACCOUNTABILITY_REPORT_DLQ_ROUTING_KEY = "accountability.report.uploaded.dlq";

    // ── Accountability Document OCR ───────────────────────────────────────────
    public static final String DOCUMENT_OCR_QUEUE       = "accountability.document.ocr.requested.queue";
    public static final String DOCUMENT_OCR_ROUTING_KEY = "accountability.document.ocr.requested";
    public static final String DOCUMENT_OCR_DLQ         = "accountability.document.ocr.requested.dlq";
    public static final String DOCUMENT_OCR_DLQ_ROUTING_KEY = "accountability.document.ocr.requested.dlq";

    @Bean
    public TopicExchange exchange() {
        return new TopicExchange(EXCHANGE);
    }


    @Bean
    public Queue accessRequestQueue() {
        return QueueBuilder
                .durable(ACCESS_REQUEST_QUEUE)
                .withArgument("x-dead-letter-exchange", EXCHANGE)
                .withArgument("x-dead-letter-routing-key", ACCESS_REQUEST_DLQ_ROUTING_KEY)
                .build();
    }

    @Bean
    public Queue accessRequestDLQ() {
        return QueueBuilder
                .durable(ACCESS_REQUEST_DLQ)
                .build();
    }

    @Bean
    public Binding accessRequestBinding() {
        return BindingBuilder
                .bind(accessRequestQueue())
                .to(exchange())
                .with(ACCESS_REQUEST_ROUTING_KEY);
    }

    @Bean
    public Binding accessRequestDLQBinding() {
        return BindingBuilder
                .bind(accessRequestDLQ())
                .to(exchange())
                .with(ACCESS_REQUEST_DLQ_ROUTING_KEY);
    }

    @Bean
    public Queue accessApprovedQueue() {
        return QueueBuilder
                .durable(ACCESS_APPROVED_QUEUE)
                .withArgument("x-dead-letter-exchange", EXCHANGE)
                .withArgument("x-dead-letter-routing-key", ACCESS_APPROVED_DLQ_ROUTING_KEY)
                .build();
    }

    @Bean
    public Queue accessApprovedDLQ() {
        return QueueBuilder
                .durable(ACCESS_APPROVED_DLQ)
                .build();
    }

    @Bean
    public Binding accessApprovedBinding() {
        return BindingBuilder
                .bind(accessApprovedQueue())
                .to(exchange())
                .with(ACCESS_APPROVED_ROUTING_KEY);
    }

    @Bean
    public Binding accessApprovedDLQBinding() {
        return BindingBuilder
                .bind(accessApprovedDLQ())
                .to(exchange())
                .with(ACCESS_APPROVED_DLQ_ROUTING_KEY);
    }

    @Bean
    public Queue accessRejectedQueue() {
        return QueueBuilder
                .durable(ACCESS_REJECTED_QUEUE)
                .withArgument("x-dead-letter-exchange", EXCHANGE)
                .withArgument("x-dead-letter-routing-key", ACCESS_REJECTED_DLQ_ROUTING_KEY)
                .build();
    }

    @Bean
    public Queue accessRejectedDLQ() {
        return QueueBuilder
                .durable(ACCESS_REJECTED_DLQ)
                .build();
    }

    @Bean
    public Binding accessRejectedBinding() {
        return BindingBuilder
                .bind(accessRejectedQueue())
                .to(exchange())
                .with(ACCESS_REJECTED_ROUTING_KEY);
    }

    @Bean
    public Binding accessRejectedDLQBinding() {
        return BindingBuilder
                .bind(accessRejectedDLQ())
                .to(exchange())
                .with(ACCESS_REJECTED_DLQ_ROUTING_KEY);
    }

    @Bean
    public Queue ocrQueue() {
        return QueueBuilder
                .durable(OCR_QUEUE)
                .withArgument("x-dead-letter-exchange", EXCHANGE)
                .withArgument("x-dead-letter-routing-key", OCR_DLQ_ROUTING_KEY)
                .build();
    }

    @Bean
    public Queue ocrDLQ() {
        return QueueBuilder
                .durable(OCR_DLQ)
                .build();
    }

    @Bean
    public Binding ocrBinding() {
        return BindingBuilder
                .bind(ocrQueue())
                .to(exchange())
                .with(OCR_ROUTING_KEY);
    }

    @Bean
    public Binding ocrDLQBinding() {
        return BindingBuilder
                .bind(ocrDLQ())
                .to(exchange())
                .with(OCR_DLQ_ROUTING_KEY);
    }


    // ── Accountability Report ─────────────────────────────────────────────────

    @Bean
    public Queue accountabilityReportQueue() {
        return QueueBuilder
                .durable(ACCOUNTABILITY_REPORT_QUEUE)
                .withArgument("x-dead-letter-exchange", EXCHANGE)
                .withArgument("x-dead-letter-routing-key", ACCOUNTABILITY_REPORT_DLQ_ROUTING_KEY)
                .build();
    }

    @Bean
    public Queue accountabilityReportDLQ() {
        return QueueBuilder
                .durable(ACCOUNTABILITY_REPORT_DLQ)
                .build();
    }

    @Bean
    public Binding accountabilityReportBinding() {
        return BindingBuilder
                .bind(accountabilityReportQueue())
                .to(exchange())
                .with(ACCOUNTABILITY_REPORT_ROUTING_KEY);
    }

    @Bean
    public Binding accountabilityReportDLQBinding() {
        return BindingBuilder
                .bind(accountabilityReportDLQ())
                .to(exchange())
                .with(ACCOUNTABILITY_REPORT_DLQ_ROUTING_KEY);
    }

    // ── Accountability Document OCR beans ─────────────────────────────────────

    @Bean
    public Queue documentOcrQueue() {
        return QueueBuilder
                .durable(DOCUMENT_OCR_QUEUE)
                .withArgument("x-dead-letter-exchange", EXCHANGE)
                .withArgument("x-dead-letter-routing-key", DOCUMENT_OCR_DLQ_ROUTING_KEY)
                .build();
    }

    @Bean
    public Queue documentOcrDLQ() {
        return QueueBuilder.durable(DOCUMENT_OCR_DLQ).build();
    }

    @Bean
    public Binding documentOcrBinding() {
        return BindingBuilder
                .bind(documentOcrQueue())
                .to(exchange())
                .with(DOCUMENT_OCR_ROUTING_KEY);
    }

    @Bean
    public Binding documentOcrDLQBinding() {
        return BindingBuilder
                .bind(documentOcrDLQ())
                .to(exchange())
                .with(DOCUMENT_OCR_DLQ_ROUTING_KEY);
    }

    // =========================
    // MESSAGE CONVERTER
    // =========================

    @Bean
    public JacksonJsonMessageConverter messageConverter() {
        return new JacksonJsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(messageConverter());
        return template;
    }

    // =========================
    // LISTENER CONTAINER FACTORY
    // =========================
    // Tuned to avoid CPU spikes: 1 consumer thread, low prefetch,
    // 1s receive timeout (prevents tight idle polling),
    // 5s recovery interval (backs off on broker disconnect).

    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(
            ConnectionFactory connectionFactory) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setMessageConverter(messageConverter());
        factory.setConcurrentConsumers(1);
        factory.setMaxConcurrentConsumers(2);
        factory.setPrefetchCount(1);
        factory.setReceiveTimeout(1_000L);       // 1s — avoid tight empty-queue polling
        factory.setRecoveryInterval(5_000L);     // 5s — backoff on reconnect
        factory.setIdleEventInterval(60_000L);   // fire idle event every 60s (not every cycle)
        factory.setDefaultRequeueRejected(false);// send failures to DLQ instead of re-queuing
        return factory;
    }

}