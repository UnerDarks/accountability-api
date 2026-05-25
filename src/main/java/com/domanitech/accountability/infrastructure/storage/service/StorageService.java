package com.domanitech.accountability.infrastructure.storage.service;

import org.springframework.web.multipart.MultipartFile;

/**
 * Abstração do serviço de armazenamento de arquivos.
 * Permite trocar a implementação (GCS, S3, local) sem alterar os consumidores.
 */
public interface StorageService {

    /**
     * Faz upload de um arquivo para o caminho indicado no bucket configurado.
     *
     * @param path caminho de destino no bucket (ex: {@code accountability/{id}/doc.pdf})
     * @param file arquivo multipart enviado pelo cliente
     * @return URL pública ou caminho de acesso ao arquivo após o upload
     */
    String upload(String path, MultipartFile file);

    /**
     * Constrói a URL de acesso público ao arquivo armazenado no caminho fornecido.
     *
     * @param path caminho do arquivo no bucket
     * @return URL pública do arquivo
     */
    String buildUrl(String path);

    /**
     * Faz download do conteúdo binário de um arquivo armazenado.
     *
     * @param path caminho do arquivo no bucket
     * @return bytes do arquivo
     */
    byte[] download(String path);

    /**
     * Remove o arquivo do bucket de armazenamento.
     *
     * @param path caminho do arquivo a ser excluído
     */
    void delete(String path);

}