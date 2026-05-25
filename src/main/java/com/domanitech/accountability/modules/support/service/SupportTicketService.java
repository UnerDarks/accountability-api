package com.domanitech.accountability.modules.support.service;

import com.domanitech.accountability.modules.identity.user.entity.UserEntity;
import com.domanitech.accountability.modules.identity.user.repository.UserRepository;
import com.domanitech.accountability.modules.support.entity.SupportTicketEntity;
import com.domanitech.accountability.modules.support.enums.TicketStatus;
import com.domanitech.accountability.modules.support.mapper.TicketMapper;
import com.domanitech.accountability.modules.support.message.service.SupportMessageService;
import com.domanitech.accountability.modules.support.repository.SupportTicketRepository;
import com.domanitech.accountability.modules.support.request.CreateTicketRequest;
import com.domanitech.accountability.modules.support.request.UpdateTicketStatusRequest;
import com.domanitech.accountability.modules.support.response.TicketResponse;
import com.domanitech.accountability.modules.support.response.TicketStatsResponse;
import com.domanitech.accountability.shared.exception.http.ForbiddenException;
import com.domanitech.accountability.shared.exception.http.NotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.YearMonth;
import java.util.List;
import java.util.Random;
import java.util.UUID;

/**
 * Serviço responsável pelo gerenciamento do ciclo de vida dos chamados de suporte.
 * Oferece operações de abertura, consulta, atribuição e atualização de status de tickets,
 * além do cálculo de estatísticas individuais do usuário.
 */
@Service
@Slf4j
public class SupportTicketService {

    private final SupportTicketRepository ticketRepository;
    private final UserRepository userRepository;
    private final SupportMessageService messageService;

    public SupportTicketService(
            SupportTicketRepository ticketRepository,
            UserRepository userRepository,
            @Lazy SupportMessageService messageService
    ) {
        this.ticketRepository = ticketRepository;
        this.userRepository = userRepository;
        this.messageService = messageService;
    }

    /**
     * Abre um novo chamado de suporte para o usuário autenticado, gerando um protocolo único
     * e postando automaticamente uma mensagem de sistema de boas-vindas.
     *
     * @param request   dados do chamado (título, descrição, categoria, prioridade)
     * @param userEmail e-mail do usuário autenticado que está abrindo o chamado
     * @return {@link TicketResponse} com os dados do chamado criado
     * @throws com.domanitech.accountability.shared.exception.http.NotFoundException
     *         se o usuário não for encontrado
     */
    @Transactional
    public TicketResponse create(CreateTicketRequest request, String userEmail) {
        UserEntity user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new NotFoundException("Usuário não encontrado"));

        String protocol = generateUniqueProtocol();

        SupportTicketEntity ticket = TicketMapper.toEntity(request, user, protocol);
        SupportTicketEntity saved = ticketRepository.save(ticket);

        messageService.postSystemMessage(saved,
                "Chamado %s aberto com sucesso. Nossa equipe responderá em breve.".formatted(protocol));

        log.info("Ticket {} aberto pelo usuário {} — categoria: {} | prioridade: {}",
                saved.getProtocol(), userEmail, saved.getCategory(), saved.getPriority());

        return TicketMapper.toResponse(saved);
    }

    /**
     * Lista todos os chamados abertos pelo usuário autenticado, ordenados do mais recente ao mais antigo.
     *
     * @param userEmail e-mail do usuário autenticado
     * @return lista de {@link TicketResponse} do usuário
     */
    @Transactional(readOnly = true)
    public List<TicketResponse> listMyTickets(String userEmail) {
        return ticketRepository.findByUserEmailOrderByCreatedAtDesc(userEmail)
                .stream()
                .map(TicketMapper::toResponse)
                .toList();
    }

    /**
     * Lista todos os chamados do sistema (visão administrativa), com filtro opcional por status.
     * Ordenados do mais recente ao mais antigo.
     *
     * @param status filtra por status do chamado; {@code null} retorna todos
     * @return lista de {@link TicketResponse}
     */
    @Transactional(readOnly = true)
    public List<TicketResponse> listAll(TicketStatus status) {
        if (status != null) {
            return ticketRepository.findByStatusOrderByCreatedAtDesc(status)
                    .stream()
                    .map(TicketMapper::toResponse)
                    .toList();
        }
        return ticketRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(TicketMapper::toResponse)
                .toList();
    }

    /**
     * Busca um chamado pelo seu UUID sem restrição de usuário (visão administrativa).
     *
     * @param id UUID do chamado
     * @return {@link TicketResponse} com os dados do chamado
     * @throws com.domanitech.accountability.shared.exception.http.NotFoundException
     *         se o chamado não for encontrado
     */
    @Transactional(readOnly = true)
    public TicketResponse findByIdAdmin(UUID id) {
        SupportTicketEntity ticket = ticketRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Ticket %s não encontrado".formatted(id)));
        return TicketMapper.toResponse(ticket);
    }

    @Transactional
    public TicketResponse assignTo(UUID id, String techEmail) {
        SupportTicketEntity ticket = ticketRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Ticket %s não encontrado".formatted(id)));
        ticket.setAssignedTo(techEmail);
        if (ticket.getStatus() == TicketStatus.OPEN) {
            ticket.setStatus(TicketStatus.IN_PROGRESS);
        }
        return TicketMapper.toResponse(ticket);
    }

    @Transactional(readOnly = true)
    public TicketResponse findById(UUID id, String userEmail) {
        SupportTicketEntity ticket = ticketRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Ticket %s não encontrado".formatted(id)));

        if (!ticket.getUser().getEmail().equals(userEmail)) {
            throw new ForbiddenException("Acesso negado ao ticket");
        }

        return TicketMapper.toResponse(ticket);
    }

    @Transactional
    public TicketResponse updateStatus(UUID id, UpdateTicketStatusRequest request) {
        SupportTicketEntity ticket = ticketRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Ticket %s não encontrado".formatted(id)));

        ticket.setStatus(request.status());

        if (request.assignedTo() != null) {
            ticket.setAssignedTo(request.assignedTo());
        }

        if (request.resolution() != null) {
            ticket.setResolution(request.resolution());
        }

        if (request.status() == TicketStatus.RESOLVED || request.status() == TicketStatus.CLOSED) {
            ticket.setResolvedAt(Instant.now());
        }

        log.info("Ticket {} atualizado para status {}", ticket.getProtocol(), request.status());

        return TicketMapper.toResponse(ticket);
    }

    @Transactional(readOnly = true)
    public TicketStatsResponse getMyStats(String userEmail) {
        long open = ticketRepository.countByUserEmailAndStatus(userEmail, TicketStatus.OPEN);
        long inProgress = ticketRepository.countByUserEmailAndStatus(userEmail, TicketStatus.IN_PROGRESS);
        long resolvedThisMonth = ticketRepository
                .findByUserEmailOrderByCreatedAtDesc(userEmail)
                .stream()
                .filter(t -> t.getResolvedAt() != null)
                .filter(t -> {
                    YearMonth now = YearMonth.now();
                    YearMonth resolved = YearMonth.from(t.getResolvedAt().atZone(ZoneOffset.UTC));
                    return now.equals(resolved);
                })
                .count();

        return new TicketStatsResponse(open, inProgress, resolvedThisMonth);
    }

    // ── helpers ──────────────────────────────────────────────────────────

    private String generateUniqueProtocol() {
        String protocol;
        int attempts = 0;
        do {
            protocol = buildProtocol();
            attempts++;
            if (attempts > 20) throw new IllegalStateException("Não foi possível gerar protocolo único");
        } while (ticketRepository.existsByProtocol(protocol));
        return protocol;
    }

    private String buildProtocol() {
        int year = java.time.LocalDate.now().getYear();
        int seq = new Random().nextInt(9000) + 1000;
        return "TI-%d-%04d".formatted(year, seq);
    }
}
