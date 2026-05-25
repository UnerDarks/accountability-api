package com.domanitech.accountability.modules.accountabilities.documents.file.controller;

import com.domanitech.accountability.infrastructure.storage.service.StorageService;
import com.domanitech.accountability.modules.accountabilities.documents.file.entity.AccountabilityDocumentEntity;
import com.domanitech.accountability.modules.accountabilities.documents.file.repository.AccountabilityDocumentRepository;
import com.domanitech.accountability.shared.exception.http.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import java.util.UUID;

/**
 * Controller REST para visualização de documentos armazenados em bucket privado.
 * Atua como proxy autenticado: recebe o JWT do cliente, busca o arquivo no GCS e o
 * retorna diretamente ao navegador, evitando exposição de URLs assinadas ou acesso público.
 */
@Tag(name = "Visualização de Documentos", description = "Proxy autenticado para visualização inline de documentos armazenados em bucket privado")
@RestController
@RequestMapping("/accountabilities/documents")
@RequiredArgsConstructor
public class DocumentPreviewController {

    private final AccountabilityDocumentRepository documentRepository;
    private final StorageService storageService;

    /**
     * Retorna o conteúdo binário de um documento para visualização inline no navegador.
     * O cabeçalho {@code Content-Disposition} é definido como {@code inline} para que
     * PDFs e imagens sejam abertos diretamente, sem forçar o download.
     *
     * @param documentId identificador UUID do documento a ser visualizado
     * @return bytes do arquivo com os cabeçalhos de tipo e disposição configurados
     * @throws NotFoundException se o documento não for encontrado
     */
    @Operation(summary = "Visualizar documento", description = "Retorna o conteúdo binário do documento para visualização inline no navegador")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Conteúdo do documento retornado com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Documento não encontrado")
    })
    @PreAuthorize("hasAuthority('ACCOUNTABILITY:DOCUMENT:READ')")
    @GetMapping("/{documentId}/preview")
    public ResponseEntity<byte[]> preview(@PathVariable UUID documentId) {

        AccountabilityDocumentEntity doc = documentRepository.findById(documentId)
                .orElseThrow(() -> new NotFoundException("Document not found"));

        byte[] bytes = storageService.download(doc.getStoragePath());

        String contentType = doc.getContentType() != null
                ? doc.getContentType()
                : MediaType.APPLICATION_OCTET_STREAM_VALUE;

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(contentType));
        // inline so browsers open in-page instead of force-downloading
        headers.set(HttpHeaders.CONTENT_DISPOSITION,
                "inline; filename=\"" + doc.getFileName().replace("\"", "'") + "\"");
        headers.setContentLength(bytes.length);

        return ResponseEntity.ok()
                .headers(headers)
                .body(bytes);
    }
}
