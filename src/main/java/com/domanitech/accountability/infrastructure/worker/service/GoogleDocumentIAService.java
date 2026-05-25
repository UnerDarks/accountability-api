package com.domanitech.accountability.infrastructure.worker.service;

import com.google.cloud.documentai.v1beta3.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Serviço responsável por enviar documentos ao Google Document AI para processamento OCR.
 * Encapsula a construção da requisição gRPC e devolve o {@link Document} resultante
 * para extração de campos estruturados pelo {@code DocumentParserService}.
 */
@Service
@RequiredArgsConstructor
public class GoogleDocumentIAService {

    private final DocumentProcessorServiceClient client;

    /**
     * Envia o conteúdo binário de um documento ao processador do Document AI especificado
     * e retorna o documento estruturado com os campos e entidades extraídas.
     *
     * @param projectId   ID do projeto GCP que contém o processador
     * @param location    região do processador (ex: {@code "us"}, {@code "eu"})
     * @param processorId ID do processador Document AI a ser utilizado
     * @param fileContent bytes do arquivo a ser processado
     * @param mimeType    tipo MIME do arquivo (ex: {@code "application/pdf"}, {@code "image/jpeg"})
     * @return documento processado com entidades, texto bruto e campos estruturados
     */
    public Document processDocument(
            String projectId,
            String location,
            String processorId,
            byte[] fileContent,
            String mimeType
    ) {
        String name = String.format(
                "projects/%s/locations/%s/processors/%s",
                projectId,
                location,
                processorId
        );

        RawDocument rawDocument = RawDocument.newBuilder()
                .setContent(com.google.protobuf.ByteString.copyFrom(fileContent))
                .setMimeType(mimeType)
                .build();

        ProcessRequest request = ProcessRequest.newBuilder()
                .setName(name)
                .setRawDocument(rawDocument)
                .build();

        ProcessResponse result = client.processDocument(request);

        return result.getDocument();
    }
}
