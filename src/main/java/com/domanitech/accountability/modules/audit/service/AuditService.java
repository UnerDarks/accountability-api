package com.domanitech.accountability.modules.audit.service;

import com.domanitech.accountability.modules.audit.entity.AuditLogEntity;
import com.domanitech.accountability.modules.audit.enums.AuditAction;
import com.domanitech.accountability.modules.audit.repository.AuditLogRepository;
import com.domanitech.accountability.modules.audit.response.AuditLogResponse;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Serviço responsável por registrar e consultar logs de auditoria do sistema.
 * Cada operação relevante é registrada de forma independente da transação principal,
 * garantindo rastreabilidade mesmo em caso de rollback.
 */
@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository repository;

    // ─── Write ────────────────────────────────────────────────────────────────

    /**
     * Registra uma entrada no log de auditoria em uma nova transação independente.
     * O ator é obtido automaticamente do contexto de segurança; caso não haja
     * usuário autenticado, o valor "sistema" é utilizado como padrão.
     *
     * @param action      ação realizada (ex.: CREATE, UPDATE, DELETE)
     * @param entityType  tipo da entidade afetada (ex.: "Accountability", "User")
     * @param entityId    identificador da entidade afetada
     * @param description descrição legível da operação realizada
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void log(AuditAction action, String entityType, String entityId, String description) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        String actorUsername = "sistema";
        if (auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken)) {
            actorUsername = auth.getName();
        }

        repository.save(AuditLogEntity.builder()
                .actorUsername(actorUsername)
                .action(action)
                .entityType(entityType)
                .entityId(entityId)
                .description(description)
                .build());
    }

    // ─── Read ─────────────────────────────────────────────────────────────────

    /**
     * Consulta o log de auditoria com filtros opcionais, retornando os registros paginados
     * em ordem decrescente de data de criação.
     *
     * @param pageable   configurações de paginação e ordenação
     * @param action     filtra por tipo de ação; {@code null} retorna todas
     * @param entityType filtra pelo tipo de entidade; {@code null} ou vazio retorna todos
     * @param search     busca livre em {@code actorUsername} e {@code description}; {@code null} ou vazio ignora
     * @param from       data/hora de início do intervalo (inclusivo); {@code null} sem limite inferior
     * @param to         data/hora de fim do intervalo (inclusivo); {@code null} sem limite superior
     * @return página de {@link AuditLogResponse} com os registros encontrados
     */
    @Transactional(readOnly = true)
    public Page<AuditLogResponse> findAll(
            Pageable pageable,
            AuditAction action,
            String entityType,
            String search,
            Instant from,
            Instant to
    ) {
        Specification<AuditLogEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (action != null) {
                predicates.add(cb.equal(root.get("action"), action));
            }
            if (entityType != null && !entityType.isBlank()) {
                predicates.add(cb.equal(root.get("entityType"), entityType));
            }
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("actorUsername")), pattern),
                        cb.like(cb.lower(root.get("description")), pattern)
                ));
            }
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), from));
            }
            if (to != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), to));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return repository.findAll(spec, pageable).map(this::toResponse);
    }

    private AuditLogResponse toResponse(AuditLogEntity e) {
        return AuditLogResponse.builder()
                .id(e.getId())
                .actorUsername(e.getActorUsername())
                .action(e.getAction())
                .entityType(e.getEntityType())
                .entityId(e.getEntityId())
                .description(e.getDescription())
                .createdAt(e.getCreatedAt())
                .build();
    }
}
