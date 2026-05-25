package com.domanitech.accountability.modules.expense.attachments.controller;

import com.domanitech.accountability.modules.expense.attachments.response.AttachmentResponse;
import com.domanitech.accountability.modules.expense.attachments.service.AttachmentService;
import com.domanitech.accountability.modules.expense.attachments.enums.AttachmentType;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.User;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import java.util.List;
import java.util.UUID;

/**
 * Controller REST responsável pelos endpoints de gerenciamento de anexos de despesas.
 * Expõe operações de upload, consulta e exclusão sob o caminho {@code /expenses/{expenseId}/attachments},
 * protegidas por autoridades específicas.
 */
@Tag(name = "Anexos de Despesas", description = "Upload, consulta e exclusão de arquivos anexados a uma despesa")
@RestController
@RequestMapping("expenses/{expenseId}/attachments")
@RequiredArgsConstructor
public class AttachmentController {

    private final AttachmentService service;

    /**
     * Realiza o upload de um arquivo como anexo de uma despesa.
     * Requer a autoridade {@code EXPENSE:ATTACHMENT:UPLOAD}.
     *
     * @param expenseId identificador da despesa à qual o anexo será vinculado
     * @param user      usuário autenticado extraído do contexto de segurança
     * @param file      arquivo a ser enviado via multipart
     * @param type      tipo do anexo (ex.: INVOICE, RECEIPT, BANK_STATEMENT, EXCEL_REPORT)
     * @return anexo criado com status HTTP 201
     */
    @Operation(summary = "Upload de anexo", description = "Realiza o upload de um arquivo como anexo de uma despesa")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Anexo enviado com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Despesa não encontrada")
    })
    @PreAuthorize("hasAuthority('EXPENSE:ATTACHMENT:UPLOAD')")
    @PostMapping
    public ResponseEntity<AttachmentResponse> upload(
            @PathVariable UUID expenseId,
            @AuthenticationPrincipal User user,
            @RequestParam("file") MultipartFile file,
            @RequestParam("type")AttachmentType type
            ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(service.upload(expenseId, file, type, user.getUsername()));
    }

    /**
     * Retorna todos os anexos de uma despesa específica.
     * Requer a autoridade {@code EXPENSE:ATTACHMENT:READ}.
     *
     * @param expenseId identificador da despesa
     * @return lista de anexos com status HTTP 200
     */
    @Operation(summary = "Listar anexos", description = "Retorna todos os anexos de uma despesa específica")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Lista retornada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Despesa não encontrada")
    })
    @PreAuthorize("hasAuthority('EXPENSE:ATTACHMENT:READ')")
    @GetMapping
    public ResponseEntity<List<AttachmentResponse>> getAll(
            @PathVariable UUID expenseId
    ) {
        return ResponseEntity
                .ok(service.findAll(expenseId));
    }

    /**
     * Remove um anexo de uma despesa, excluindo o arquivo do armazenamento e o registro do banco.
     * Requer a autoridade {@code EXPENSE:ATTACHMENT:DELETE}.
     *
     * @param expenseId identificador da despesa proprietária do anexo
     * @param id        identificador único do anexo a ser removido
     * @return resposta sem conteúdo com status HTTP 204
     */
    @Operation(summary = "Excluir anexo", description = "Remove um anexo da despesa e do armazenamento")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Anexo removido com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Anexo ou despesa não encontrado")
    })
    @PreAuthorize("hasAuthority('EXPENSE:ATTACHMENT:DELETE')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable UUID expenseId,
            @PathVariable UUID id
    ) {
        service.delete(expenseId, id);
        return ResponseEntity.noContent().build();
    }


}
