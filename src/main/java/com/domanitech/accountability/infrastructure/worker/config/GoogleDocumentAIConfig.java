package com.domanitech.accountability.infrastructure.worker.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.cloud.documentai.v1beta3.DocumentProcessorServiceClient;
import com.google.cloud.documentai.v1beta3.DocumentProcessorServiceSettings;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;

/**
 * Configuração do cliente do Google Document AI.
 * Credenciais carregadas via GOOGLE_APPLICATION_CREDENTIALS (Application Default Credentials).
 */
@Configuration
public class GoogleDocumentAIConfig {

    @Bean
    public DocumentProcessorServiceClient serviceClient() throws IOException {
        GoogleCredentials credentials = GoogleCredentials.getApplicationDefault();
        DocumentProcessorServiceSettings settings = DocumentProcessorServiceSettings.newBuilder()
                .setCredentialsProvider(() -> credentials)
                .build();
        return DocumentProcessorServiceClient.create(settings);
    }
}
