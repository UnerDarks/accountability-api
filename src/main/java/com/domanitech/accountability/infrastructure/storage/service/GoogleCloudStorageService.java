package com.domanitech.accountability.infrastructure.storage.service;

import com.google.cloud.storage.Blob;
import com.google.cloud.storage.BlobId;
import com.google.cloud.storage.BlobInfo;
import com.google.cloud.storage.Storage;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

/**
 * Implementação de {@link StorageService} usando o Google Cloud Storage (GCS).
 * Valida tipo e tamanho do arquivo antes do upload e utiliza o bucket configurado
 * pela propriedade {@code google.cloud.storage.bucket}.
 */
@Service
@RequiredArgsConstructor
public class GoogleCloudStorageService implements StorageService{

    private final Storage storage;

    @Value("${google.cloud.storage.bucket}")
    private String bucket;

    private static final long MAX_SIZE = 10 * 1024 * 1024;

    private static final List<String> ALLOWED_TYPES = List.of(
            "application/pdf",
            "image/png",
            "image/jpeg",
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    );

    @Override
    public String upload(String path, MultipartFile file) {

        if (!ALLOWED_TYPES.contains(file.getContentType())) {
            throw new RuntimeException("Unsupported file type");
        }

        if (file.getSize() > MAX_SIZE) {
            throw new RuntimeException("File too large");
        }

        try {

            BlobId blobId = BlobId.of(bucket, path);

            BlobInfo blobInfo = BlobInfo.newBuilder(blobId)
                    .setContentType(file.getContentType())
                    .setContentDisposition("inline; filename=\"" + file.getOriginalFilename() + "\"")
                    .build();

            storage.createFrom(blobInfo, file.getInputStream());

            return path;

        } catch (IOException ex) {
            throw new RuntimeException("Failed to upload file", ex);
        }
    }

    @Override
    public byte[] download(String path) {
        Blob blob = storage.get(bucket, path);

        if (blob == null) {
            throw new RuntimeException("File not found in storage: " + path);
        }

        return blob.getContent();
    }

    @Override
    public void delete(String path) {
        storage.delete(bucket, path);
    }


    public String buildUrl(String path) {
        return "https://storage.googleapis.com/" + bucket + "/" + path;
    }

}
