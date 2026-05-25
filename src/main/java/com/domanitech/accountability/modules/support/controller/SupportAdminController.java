package com.domanitech.accountability.modules.support.controller;

import com.domanitech.accountability.modules.support.enums.TicketStatus;
import com.domanitech.accountability.modules.support.message.request.SendMessageRequest;
import com.domanitech.accountability.modules.support.message.response.MessageResponse;
import com.domanitech.accountability.modules.support.message.service.SupportMessageService;
import com.domanitech.accountability.modules.support.request.UpdateTicketStatusRequest;
import com.domanitech.accountability.modules.support.response.TicketResponse;
import com.domanitech.accountability.modules.support.service.SupportTicketService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import java.util.List;
import java.util.UUID;

/**
 * Controller REST para gerenciamento administrativo de chamados de suporte.
 * Expõe operações restritas a técnicos e administradores: listar todos os tickets,
 * responder como técnico, atribuir a si mesmo e atualizar status.
 */
@Tag(name = "Suporte Administrativo", description = "Gerenciamento administrativo de chamados de suporte: listagem, atendimento técnico, atribuição e atualização de status")
@RestController
@RequestMapping("/support/admin/tickets")
@RequiredArgsConstructor
public class SupportAdminController {

    private final SupportTicketService ticketService;
    private final SupportMessageService messageService;

    /**
     * Lista todos os chamados de suporte, com filtro opcional por status.
     *
     * @param status status desejado para filtrar; {@code null} retorna todos
     * @return lista de chamados
     */
    @Operation(summary = "Listar todos os chamados", description = "Retorna todos os chamados de suporte com filtro opcional por status")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Chamados retornados com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    @PreAuthorize("hasAuthority('SUPPORT:TICKET:MANAGE')")
    @GetMapping
    public ResponseEntity<List<TicketResponse>> listAll(
            @RequestParam(required = false) TicketStatus status
    ) {
        return ResponseEntity.ok(ticketService.listAll(status));
    }

    /**
     * Retorna os detalhes de um chamado pelo seu identificador, sem validação de propriedade.
     *
     * @param id identificador UUID do chamado
     * @return detalhes do chamado
     */
    @Operation(summary = "Buscar chamado por ID (admin)", description = "Retorna os detalhes de qualquer chamado pelo identificador sem validar propriedade")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Chamado encontrado"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Chamado não encontrado")
    })
    @PreAuthorize("hasAuthority('SUPPORT:TICKET:MANAGE')")
    @GetMapping("/{id}")
    public ResponseEntity<TicketResponse> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(ticketService.findByIdAdmin(id));
    }

    /**
     * Lista todas as mensagens de um chamado sem verificar a propriedade.
     *
     * @param id identificador UUID do chamado
     * @return lista de mensagens em ordem cronológica
     */
    @Operation(summary = "Listar mensagens do chamado (admin)", description = "Retorna todas as mensagens de um chamado em ordem cronológica sem verificar propriedade")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Mensagens retornadas com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Chamado não encontrado")
    })
    @PreAuthorize("hasAuthority('SUPPORT:MESSAGE:MANAGE')")
    @GetMapping("/{id}/messages")
    public ResponseEntity<List<MessageResponse>> listMessages(@PathVariable UUID id) {
        return ResponseEntity.ok(messageService.listMessagesAdmin(id));
    }

    /**
     * Envia uma mensagem como técnico em um chamado. Se o chamado estiver {@code OPEN},
     * é movido automaticamente para {@code IN_PROGRESS} e atribuído ao técnico.
     *
     * @param id      identificador UUID do chamado
     * @param request conteúdo da mensagem
     * @param user    técnico autenticado
     * @return mensagem criada com status HTTP 201
     */
    @Operation(summary = "Responder como técnico", description = "Envia uma mensagem de técnico no chamado; se OPEN, move automaticamente para IN_PROGRESS e atribui ao técnico")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Mensagem enviada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Chamado não encontrado")
    })
    @PreAuthorize("hasAuthority('SUPPORT:MESSAGE:MANAGE')")
    @PostMapping("/{id}/messages")
    public ResponseEntity<MessageResponse> sendTechnicianMessage(
            @PathVariable UUID id,
            @Valid @RequestBody SendMessageRequest request,
            @AuthenticationPrincipal UserDetails user
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(messageService.sendTechnicianMessage(id, request, user.getUsername()));
    }

    /**
     * Atualiza o status de um chamado.
     *
     * @param id      identificador UUID do chamado
     * @param request novo status desejado
     * @return chamado com o status atualizado
     */
    @Operation(summary = "Atualizar status do chamado (admin)", description = "Altera o status de qualquer chamado de suporte")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Status atualizado com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Chamado não encontrado")
    })
    @PreAuthorize("hasAuthority('SUPPORT:TICKET:MANAGE')")
    @PatchMapping("/{id}/status")
    public ResponseEntity<TicketResponse> updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateTicketStatusRequest request
    ) {
        return ResponseEntity.ok(ticketService.updateStatus(id, request));
    }

    /**
     * Atribui um chamado ao técnico autenticado.
     *
     * @param id   identificador UUID do chamado
     * @param user técnico autenticado que assumirá o atendimento
     * @return chamado com o campo {@code assignedTo} atualizado
     */
    @Operation(summary = "Atribuir chamado a mim", description = "Atribui o chamado ao técnico autenticado para atendimento")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Chamado atribuído com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Chamado não encontrado")
    })
    @PreAuthorize("hasAuthority('SUPPORT:TICKET:MANAGE')")
    @PatchMapping("/{id}/assign")
    public ResponseEntity<TicketResponse> assignToMe(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails user
    ) {
        return ResponseEntity.ok(ticketService.assignTo(id, user.getUsername()));
    }
}
