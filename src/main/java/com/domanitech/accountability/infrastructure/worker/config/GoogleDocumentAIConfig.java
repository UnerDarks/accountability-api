package com.domanitech.accountability.infrastructure.worker.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.cloud.documentai.v1beta3.DocumentProcessorServiceClient;
import com.google.cloud.documentai.v1beta3.DocumentProcessorServiceSettings;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;

/**
 * Configuração do cliente do Google Document AI.
 * Instancia o bean {@link DocumentProcessorServiceClient} autenticado com as credenciais
 * de conta de serviço em {@code classpath:gcp/service-account.json}.
 */
@Configuration
public class GoogleDocumentAIConfig {

    @Bean
    public DocumentProcessorServiceClient serviceClient() throws IOException {

        ClassPathResource resource = new ClassPathResource("gcp/service-account.json");

        GoogleCredentials credentials =
                GoogleCredentials.fromStream(resource.getInputStream());

        DocumentProcessorServiceSettings settings =
                DocumentProcessorServiceSettings.newBuilder()
                        .setCredentialsProvider(() -> credentials)
                        .build();

        return DocumentProcessorServiceClient.create(settings);
    }
}
