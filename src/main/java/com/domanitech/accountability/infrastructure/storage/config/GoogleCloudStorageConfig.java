package com.domanitech.accountability.infrastructure.storage.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.cloud.storage.Storage;
import com.google.cloud.storage.StorageOptions;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;

/**
 * Configuração do cliente do Google Cloud Storage.
 * Instancia o bean {@link Storage} autenticado com as credenciais de conta de serviço
 * localizadas em {@code classpath:gcp/service-account.json}.
 */
@Configuration
public class GoogleCloudStorageConfig {

    @Bean
    public Storage storage() throws IOException {

        ClassPathResource resource = new ClassPathResource("gcp/service-account.json");

        GoogleCredentials credentials =
                GoogleCredentials.fromStream(resource.getInputStream());

        return StorageOptions.newBuilder()
                .setCredentials(credentials)
                .build()
                .getService();
    }
}
