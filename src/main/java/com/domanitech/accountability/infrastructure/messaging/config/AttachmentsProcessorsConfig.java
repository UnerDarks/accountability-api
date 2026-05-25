package com.domanitech.accountability.infrastructure.messaging.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Propriedades de configuração dos processadores do Google Document AI utilizados
 * para processar comprovantes ({@code receipt}) e notas fiscais ({@code invoice}).
 * Mapeadas a partir do prefixo {@code google.cloud.document-ai.processors}.
 */
@Configuration
@ConfigurationProperties(prefix = "google.cloud.document-ai.processors")
@Data
public class AttachmentsProcessorsConfig {
    private String receipt;
    private String invoice;
}
