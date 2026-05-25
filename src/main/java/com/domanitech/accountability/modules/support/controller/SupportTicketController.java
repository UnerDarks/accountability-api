package com.domanitech.accountability.modules.support.controller;

import com.domanitech.accountability.modules.support.message.request.SendMessageRequest;
import com.domanitech.accountability.modules.support.message.response.MessageResponse;
import com.domanitech.accountability.modules.support.message.service.SupportMessageService;
import com.domanitech.accountability.modules.support.request.CreateTicketRequest;
import com.domanitech.accountability.modules.support.request.UpdateTicketStatusRequest;
import com.domanitech.accountability.modules.support.response.TicketResponse;
import com.domanitech.accountability.modules.support.response.TicketStatsResponse;
import com.domanitech.accountability.modules.support.service.SupportTicketService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import java.util.List;
import java.util.UUID;

/**
 * Controller REST para gerenciamento de chamados de suporte do usuário autenticado.
 * Permite abrir, consultar, atualizar e encerrar tickets, além de trocar mensagens.
 */
@Tag(name = "Chamados de Suporte", description = "Abertura, consulta, atualização, encerramento e troca de mensagens em chamados de suporte")
@RestController
@RequestMapping("/support/tickets")
@RequiredArgsConstructor
public class SupportTicketController {

    private final SupportTicketService ticketService;
    private final SupportMessageService messageService;

    // ── Ticket CRUD ───────────────────────────────────────────────────────

    /**
     * Abre um novo chamado de suporte para o usuário autenticado.
     *
     * @param request dados do chamado (título, descrição, categoria e prioridade)
     * @param user    usuário autenticado
     * @return chamado criado com status HTTP 201
     */
    @Operation(summary = "Abrir chamado de suporte", description = "Abre um novo chamado de suporte para o usuário autenticado")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Chamado criado com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    @PreAuthorize("hasAuthority('SUPPORT:TICKET:CREATE')")
    @PostMapping
    public ResponseEntity<TicketResponse> create(
            @Valid @RequestBody CreateTicketRequest request,
            @AuthenticationPrincipal UserDetails user
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ticketService.create(request, user.getUsername()));
    }

    /**
     * Retorna todos os chamados abertos pelo usuário autenticado.
     *
     * @param user usuário autenticado
     * @return lista de tickets do usuário
     */
    @Operation(summary = "Meus chamados", description = "Retorna todos os chamados de suporte do usuário autenticado")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Chamados retornados com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    @PreAuthorize("hasAuthority('SUPPORT:TICKET:READ')")
    @GetMapping
    public ResponseEntity<List<TicketResponse>> listMine(
            @AuthenticationPrincipal UserDetails user
    ) {
        return ResponseEntity.ok(ticketService.listMyTickets(user.getUsername()));
    }

    /**
     * Retorna as estatísticas de chamados do usuário autenticado (totais por status).
     *
     * @param user usuário autenticado
     * @return estatísticas consolidadas dos tickets do usuário
     */
    @Operation(summary = "Estatísticas dos meus chamados", description = "Retorna totais de chamados por status para o usuário autenticado")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Estatísticas retornadas com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    @PreAuthorize("hasAuthority('SUPPORT:TICKET:READ')")
    @GetMapping("/stats")
    public ResponseEntity<TicketStatsResponse> myStats(
            @AuthenticationPrincipal UserDetails user
    ) {
        return ResponseEntity.ok(ticketService.getMyStats(user.getUsername()));
    }

    /**
     * Retorna os detalhes de um chamado específico do usuário autenticado.
     *
     * @param id   identificador UUID do chamado
     * @param user usuário autenticado
     * @return detalhes do chamado
     */
    @Operation(summary = "Buscar chamado por ID", description = "Retorna detalhes de um chamado do usuário autenticado")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Chamado encontrado"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão ou chamado não pertence ao usuário"),
        @ApiResponse(responseCode = "404", description = "Chamado não encontrado")
    })
    @PreAuthorize("hasAuthority('SUPPORT:TICKET:READ')")
    @GetMapping("/{id}")
    public ResponseEntity<TicketResponse> findById(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails user
    ) {
        return ResponseEntity.ok(ticketService.findById(id, user.getUsername()));
    }

    /**
     * Atualiza o status de um chamado.
     *
     * @param id      identificador UUID do chamado
     * @param request novo status desejado
     * @return chamado com o status atualizado
     */
    @Operation(summary = "Atualizar status do chamado", description = "Altera o status de um chamado de suporte")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Status atualizado com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Chamado não encontrado")
    })
    @PreAuthorize("hasAuthority('SUPPORT:TICKET:UPDATE')")
    @PatchMapping("/{id}/status")
    public ResponseEntity<TicketResponse> updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateTicketStatusRequest request
    ) {
        return ResponseEntity.ok(ticketService.updateStatus(id, request));
    }

    // ── Messages ──────────────────────────────────────────────────────────

    /**
     * Lista as mensagens de um chamado do usuário autenticado em ordem cronológica.
     *
     * @param id   identificador UUID do chamado
     * @param user usuário autenticado
     * @return lista de mensagens do chamado
     */
    @Operation(summary = "Listar mensagens do chamado", description = "Retorna as mensagens de um chamado em ordem cronológica")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Mensagens retornadas com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão ou chamado não pertence ao usuário"),
        @ApiResponse(responseCode = "404", description = "Chamado não encontrado")
    })
    @PreAuthorize("hasAuthority('SUPPORT:MESSAGE:READ')")
    @GetMapping("/{id}/messages")
    public ResponseEntity<List<MessageResponse>> listMessages(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails user
    ) {
        return ResponseEntity.ok(messageService.listMessages(id, user.getUsername()));
    }

    /**
     * Envia uma mensagem do usuário em um chamado.
     *
     * @param id      identificador UUID do chamado
     * @param request conteúdo da mensagem
     * @param user    usuário autenticado
     * @return mensagem criada com status HTTP 201
     */
    @Operation(summary = "Enviar mensagem no chamado", description = "Envia uma mensagem do usuário em um chamado de suporte")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Mensagem enviada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Chamado não encontrado")
    })
    @PreAuthorize("hasAuthority('SUPPORT:MESSAGE:SEND')")
    @PostMapping("/{id}/messages")
    public ResponseEntity<MessageResponse> sendMessage(
            @PathVariable UUID id,
            @Valid @RequestBody SendMessageRequest request,
            @AuthenticationPrincipal UserDetails user
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(messageService.sendMessage(id, request, user.getUsername()));
    }

    /**
     * Encerra um chamado a pedido do usuário autenticado.
     *
     * @param id   identificador UUID do chamado
     * @param user usuário autenticado
     * @return resposta vazia com status HTTP 204
     */
    @Operation(summary = "Encerrar chamado", description = "Encerra um chamado de suporte a pedido do usuário")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Chamado encerrado com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Chamado não encontrado")
    })
    @PreAuthorize("hasAuthority('SUPPORT:TICKET:CLOSE')")
    @PatchMapping("/{id}/close")
    public ResponseEntity<Void> closeTicket(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails user
    ) {
        messageService.closeTicket(id, user.getUsername());
        return ResponseEntity.noContent().build();
    }
}
