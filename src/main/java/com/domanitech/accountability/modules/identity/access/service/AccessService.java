package com.domanitech.accountability.modules.identity.access.service;

import com.domanitech.accountability.infrastructure.messaging.event.AccessRequestApprovedEvent;
import com.domanitech.accountability.infrastructure.messaging.event.AccessRequestCreatedEvent;
import com.domanitech.accountability.infrastructure.messaging.event.AccessRequestRejectedEvent;
import com.domanitech.accountability.infrastructure.messaging.producer.AccessRequestProducer;
import com.domanitech.accountability.modules.identity.access.entity.AccessEntity;
import com.domanitech.accountability.modules.identity.access.enums.AccessStatus;
import com.domanitech.accountability.modules.identity.access.repository.AccessRepository;
import com.domanitech.accountability.modules.identity.access.request.RequestAccessDTO;
import com.domanitech.accountability.modules.identity.access.response.AccessResponse;
import com.domanitech.accountability.modules.audit.enums.AuditAction;
import com.domanitech.accountability.modules.audit.service.AuditService;
import com.domanitech.accountability.modules.identity.role.repository.RoleRepository;
import com.domanitech.accountability.modules.identity.user.entity.UserEntity;
import com.domanitech.accountability.modules.identity.user.entity.UserRoleEntity;
import com.domanitech.accountability.modules.identity.user.entity.UserRoleId;
import com.domanitech.accountability.modules.identity.user.repository.UserRepository;
import com.domanitech.accountability.modules.identity.user.repository.UserRoleRepository;
import com.domanitech.accountability.shared.exception.http.ConflictException;
import com.domanitech.accountability.shared.exception.http.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

/**
 * Serviço responsável pelo fluxo completo de solicitações de acesso ao sistema,
 * incluindo criação de requisições, aprovação com provisionamento de usuário e role,
 * rejeição e publicação de eventos via mensageria, com registro de auditoria.
 */
@Service
@RequiredArgsConstructor
public class AccessService {

    private final AccessRepository repository;
    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AccessRequestProducer producer;
    private final AuditService auditService;

    // ─── Queries ───────────────────────────────────────────────────────────────

    /**
     * Retorna todas as solicitações de acesso ordenadas pela data de criação (mais recentes primeiro).
     *
     * @return lista de {@link AccessResponse} com todas as solicitações
     */
    @Transactional(readOnly = true)
    public List<AccessResponse> listAll() {
        return repository.findAllByOrderByCreatedAtDesc()
                .stream().map(this::toResponse).toList();
    }

    /**
     * Retorna apenas as solicitações de acesso com status {@code PENDING},
     * ordenadas pela data de criação (mais recentes primeiro).
     *
     * @return lista de {@link AccessResponse} com as solicitações pendentes
     */
    @Transactional(readOnly = true)
    public List<AccessResponse> listPending() {
        return repository.findByStatusOrderByCreatedAtDesc(AccessStatus.PENDING)
                .stream().map(this::toResponse).toList();
    }

    private AccessResponse toResponse(AccessEntity e) {
        return AccessResponse.builder()
                .id(e.getId())
                .username(e.getUsername())
                .email(e.getEmail())
                .reason(e.getReason())
                .requestedRole(e.getRequestedRole())
                .status(e.getStatus())
                .createdAt(e.getCreatedAt())
                .build();
    }

    // ─── Commands ──────────────────────────────────────────────────────────────

    /**
     * Registra uma nova solicitação de acesso ao sistema e publica o evento de criação via mensageria.
     *
     * @param dto dados da solicitação (username, e-mail, justificativa e role solicitada)
     * @throws ConflictException se o e-mail informado já possuir uma conta ativa no sistema
     */
    @Transactional
    public void createRequestAccess(RequestAccessDTO dto) {

        if (userRepository.existsByEmail(dto.email())) {
            throw new ConflictException("Este e-mail já possui acesso ao sistema.");
        }

        AccessEntity entity = AccessEntity.builder()
                .username(dto.username())
                .email(dto.email())
                .reason(dto.justification())
                .requestedRole(dto.role())
                .status(AccessStatus.PENDING)
                .build();

        AccessEntity saved = repository.save(entity);

        producer.publishAccessRequestCreated(
                new AccessRequestCreatedEvent(
                        saved.getId(),
                        saved.getUsername(),
                        saved.getEmail()
                )
        );
    }

    /**
     * Aprova uma solicitação de acesso pendente, cria o usuário com um token de setup de senha
     * (válido por 48h), atribui a role indicada (ou a role padrão {@code USER}),
     * registra auditoria e publica o evento de aprovação via mensageria.
     *
     * @param requestId UUID da solicitação de acesso a ser aprovada
     * @param roleId    UUID da role a ser atribuída ao novo usuário (pode ser {@code null}
     *                  para usar a role padrão)
     * @throws NotFoundException se a solicitação não for encontrada
     * @throws ConflictException se a solicitação já tiver sido processada ou se o e-mail já possuir conta
     */
    @Transactional
    public void approveRequestAccess(UUID requestId, UUID roleId) {

        AccessEntity access = repository.findById(requestId)
                .orElseThrow(() -> new NotFoundException("Solicitação de acesso não encontrada"));

        if (access.getStatus() != AccessStatus.PENDING) {
            throw new ConflictException("A solicitação já foi processada.");
        }

        if (userRepository.existsByEmail(access.getEmail())) {
            throw new ConflictException("Já existe um usuário com este e-mail.");
        }

        String setupToken = UUID.randomUUID().toString();

        UserEntity user = UserEntity.builder()
                .username(access.getUsername())
                .email(access.getEmail())
                .password(passwordEncoder.encode(UUID.randomUUID().toString()))
                .phone("")
                .mustSetPassword(true)
                .setupToken(setupToken)
                .setupTokenExpiresAt(Instant.now().plus(48, ChronoUnit.HOURS))
                .build();

        UserEntity savedUser = userRepository.save(user);

        if (roleId != null) {
            roleRepository.findById(roleId).ifPresent(role -> {
                UserRoleEntity userRole = UserRoleEntity.builder()
                        .id(new UserRoleId(savedUser.getId(), role.getId()))
                        .user(savedUser)
                        .role(role)
                        .build();
                userRoleRepository.save(userRole);
            });
        } else {
            // Fallback: always assign the default USER role from DB
            roleRepository.findByName("USER").ifPresent(defaultRole ->
                    userRoleRepository.save(UserRoleEntity.builder()
                            .id(new UserRoleId(savedUser.getId(), defaultRole.getId()))
                            .user(savedUser)
                            .role(defaultRole)
                            .build())
            );
        }

        access.setStatus(AccessStatus.APPROVED);
        repository.save(access);

        auditService.log(AuditAction.APPROVE, "ACCESS_REQUEST", access.getId().toString(),
                "Solicitação aprovada: " + access.getUsername() + " (" + access.getEmail() + ")");

        producer.publishAccessApproved(
                AccessRequestApprovedEvent.builder()
                        .id(access.getId())
                        .username(access.getUsername())
                        .email(access.getEmail())
                        .setupToken(setupToken)
                        .build()
        );
    }

    /**
     * Rejeita uma solicitação de acesso pendente, registra auditoria
     * e publica o evento de rejeição com o motivo via mensageria.
     *
     * @param requestId UUID da solicitação de acesso a ser rejeitada
     * @param reason    motivo da rejeição (opcional)
     * @throws NotFoundException se a solicitação não for encontrada
     * @throws ConflictException se a solicitação já tiver sido processada anteriormente
     */
    @Transactional
    public void rejectRequestAccess(UUID requestId, String reason) {

        AccessEntity access = repository.findById(requestId)
                .orElseThrow(() -> new NotFoundException("Solicitação de acesso não encontrada"));

        if (access.getStatus() != AccessStatus.PENDING) {
            throw new ConflictException("A solicitação já foi processada.");
        }

        access.setStatus(AccessStatus.REJECTED);
        repository.save(access);

        auditService.log(AuditAction.REJECT, "ACCESS_REQUEST", access.getId().toString(),
                "Solicitação rejeitada: " + access.getUsername() + " (" + access.getEmail() + ")");

        producer.publishAccessRejected(
                AccessRequestRejectedEvent.builder()
                        .id(access.getId())
                        .username(access.getUsername())
                        .email(access.getEmail())
                        .reason(reason)
                        .build()
        );
    }
}
