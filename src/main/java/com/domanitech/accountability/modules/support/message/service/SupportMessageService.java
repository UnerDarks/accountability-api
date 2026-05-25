package com.domanitech.accountability.modules.support.message.service;

import com.domanitech.accountability.modules.identity.user.entity.UserEntity;
import com.domanitech.accountability.modules.identity.user.repository.UserRepository;
import com.domanitech.accountability.modules.support.entity.SupportTicketEntity;
import com.domanitech.accountability.modules.support.enums.TicketStatus;
import com.domanitech.accountability.modules.support.message.entity.SupportMessageEntity;
import com.domanitech.accountability.modules.support.message.enums.MessageSenderRole;
import com.domanitech.accountability.modules.support.message.mapper.MessageMapper;
import com.domanitech.accountability.modules.support.message.repository.SupportMessageRepository;
import com.domanitech.accountability.modules.support.message.request.SendMessageRequest;
import com.domanitech.accountability.modules.support.message.response.MessageResponse;
import com.domanitech.accountability.modules.support.repository.SupportTicketRepository;
import com.domanitech.accountability.shared.exception.http.ForbiddenException;
import com.domanitech.accountability.shared.exception.http.NotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Serviço responsável pelo envio e consulta de mensagens em chamados de suporte.
 * Suporta mensagens de usuários e de técnicos, encerramento de chamados pelo usuário
 * e re-abertura automática ao receber nova mensagem em ticket resolvido.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SupportMessageService {

    private final SupportMessageRepository messageRepository;
    private final SupportTicketRepository ticketRepository;
    private final UserRepository userRepository;

    /**
     * Lista todas as mensagens de um chamado em ordem cronológica crescente.
     * Valida que o usuário autenticado é o dono do ticket.
     *
     * @param ticketId  identificador UUID do chamado
     * @param userEmail e-mail do usuário autenticado
     * @return lista de mensagens do chamado ordenadas pela data de criação
     * @throws NotFoundException  se o chamado não for encontrado
     * @throws ForbiddenException se o usuário não for o dono do chamado
     */
    @Transactional(readOnly = true)
    public List<MessageResponse> listMessages(UUID ticketId, String userEmail) {
        SupportTicketEntity ticket = findTicketForUser(ticketId, userEmail);
        return messageRepository.findByTicketIdOrderByCreatedAtAsc(ticket.getId())
                .stream()
                .map(MessageMapper::toResponse)
                .toList();
    }

    /**
     * Envia uma mensagem do usuário em um chamado aberto ou em andamento.
     * Se o ticket estava com status {@code RESOLVED}, é reaberto automaticamente como {@code IN_PROGRESS}.
     *
     * @param ticketId  identificador UUID do chamado
     * @param request   conteúdo da mensagem
     * @param userEmail e-mail do usuário autenticado
     * @return mensagem criada
     * @throws ForbiddenException se o chamado estiver encerrado ou pertencer a outro usuário
     */
    @Transactional
    public MessageResponse sendMessage(UUID ticketId, SendMessageRequest request, String userEmail) {
        SupportTicketEntity ticket = findTicketForUser(ticketId, userEmail);

        if (ticket.getStatus() == TicketStatus.CLOSED) {
            throw new ForbiddenException("Não é possível enviar mensagens em um chamado encerrado");
        }

        UserEntity sender = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new NotFoundException("Usuário não encontrado"));

        SupportMessageEntity message = SupportMessageEntity.builder()
                .ticket(ticket)
                .sender(sender)
                .senderRole(MessageSenderRole.USER)
                .senderName(sender.getUsername())
                .content(request.content())
                .build();

        SupportMessageEntity saved = messageRepository.save(message);

        // Reopen ticket to IN_PROGRESS if it was resolved
        if (ticket.getStatus() == TicketStatus.RESOLVED) {
            ticket.setStatus(TicketStatus.IN_PROGRESS);
            ticket.setResolvedAt(null);
            ticketRepository.save(ticket);
        }

        return MessageMapper.toResponse(saved);
    }

    /**
     * Lista todas as mensagens de um chamado sem verificar a propriedade do ticket.
     * Utilizado por técnicos e administradores com permissão {@code SUPPORT:MESSAGE:MANAGE}.
     *
     * @param ticketId identificador UUID do chamado
     * @return lista de mensagens ordenadas pela data de criação
     * @throws NotFoundException se o chamado não for encontrado
     */
    @Transactional(readOnly = true)
    public List<MessageResponse> listMessagesAdmin(UUID ticketId) {
        ticketRepository.findById(ticketId)
                .orElseThrow(() -> new NotFoundException("Ticket %s não encontrado".formatted(ticketId)));
        return messageRepository.findByTicketIdOrderByCreatedAtAsc(ticketId)
                .stream()
                .map(MessageMapper::toResponse)
                .toList();
    }

    /**
     * Envia uma mensagem como técnico em um chamado. Se o ticket ainda estiver {@code OPEN},
     * é automaticamente movido para {@code IN_PROGRESS} e atribuído ao técnico.
     *
     * @param ticketId  identificador UUID do chamado
     * @param request   conteúdo da mensagem
     * @param techEmail e-mail do técnico autenticado
     * @return mensagem criada
     * @throws ForbiddenException se o chamado estiver encerrado
     */
    @Transactional
    public MessageResponse sendTechnicianMessage(UUID ticketId, SendMessageRequest request, String techEmail) {
        SupportTicketEntity ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new NotFoundException("Ticket %s não encontrado".formatted(ticketId)));

        if (ticket.getStatus() == TicketStatus.CLOSED) {
            throw new ForbiddenException("Não é possível responder a um chamado encerrado");
        }

        UserEntity tech = userRepository.findByEmail(techEmail)
                .orElseThrow(() -> new NotFoundException("Usuário não encontrado"));

        SupportMessageEntity message = SupportMessageEntity.builder()
                .ticket(ticket)
                .sender(tech)
                .senderRole(MessageSenderRole.TECHNICIAN)
                .senderName(tech.getUsername())
                .content(request.content())
                .build();

        // Auto-assign and move to IN_PROGRESS if still OPEN
        if (ticket.getStatus() == TicketStatus.OPEN) {
            ticket.setStatus(TicketStatus.IN_PROGRESS);
            ticket.setAssignedTo(tech.getUsername());
            ticketRepository.save(ticket);
        }

        SupportMessageEntity saved = messageRepository.save(message);
        log.info("Técnico {} respondeu ao ticket {}", techEmail, ticket.getProtocol());
        return MessageMapper.toResponse(saved);
    }

    /**
     * Encerra um chamado a pedido do usuário, definindo o status como {@code CLOSED} e
     * inserindo uma mensagem de sistema para registrar o encerramento.
     *
     * @param ticketId  identificador UUID do chamado
     * @param userEmail e-mail do usuário autenticado
     * @throws ForbiddenException se o chamado já estiver encerrado ou pertencer a outro usuário
     */
    @Transactional
    public void closeTicket(UUID ticketId, String userEmail) {
        SupportTicketEntity ticket = findTicketForUser(ticketId, userEmail);

        if (ticket.getStatus() == TicketStatus.CLOSED) {
            throw new ForbiddenException("Chamado já está encerrado");
        }

        ticket.setStatus(TicketStatus.CLOSED);
        ticket.setResolvedAt(Instant.now());

        SupportMessageEntity systemMsg = SupportMessageEntity.builder()
                .ticket(ticket)
                .senderRole(MessageSenderRole.SYSTEM)
                .senderName("Sistema")
                .content("Chamado encerrado pelo usuário.")
                .build();

        messageRepository.save(systemMsg);
        log.info("Ticket {} encerrado pelo usuário {}", ticket.getProtocol(), userEmail);
    }

    // ── internal ──────────────────────────────────────────────────────────

    public void postSystemMessage(SupportTicketEntity ticket, String content) {
        SupportMessageEntity msg = SupportMessageEntity.builder()
                .ticket(ticket)
                .senderRole(MessageSenderRole.SYSTEM)
                .senderName("Sistema")
                .content(content)
                .build();
        messageRepository.save(msg);
    }

    private SupportTicketEntity findTicketForUser(UUID ticketId, String userEmail) {
        SupportTicketEntity ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new NotFoundException("Ticket %s não encontrado".formatted(ticketId)));

        if (!ticket.getUser().getEmail().equals(userEmail)) {
            throw new ForbiddenException("Acesso negado ao ticket");
        }

        return ticket;
    }
}
