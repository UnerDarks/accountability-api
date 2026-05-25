package com.domanitech.accountability.modules.notification.service;

import com.domanitech.accountability.modules.identity.user.entity.UserEntity;
import com.domanitech.accountability.modules.identity.user.entity.UserRoleEntity;
import com.domanitech.accountability.modules.identity.user.repository.UserRepository;
import com.domanitech.accountability.modules.identity.user.repository.UserRoleRepository;
import com.domanitech.accountability.modules.identity.role.repository.RoleRepository;
import com.domanitech.accountability.modules.notification.entity.NotificationEntity;
import com.domanitech.accountability.modules.notification.enums.NotificationType;
import com.domanitech.accountability.modules.notification.repository.NotificationRepository;
import com.domanitech.accountability.modules.notification.response.NotificationResponse;
import com.domanitech.accountability.shared.exception.http.NotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Serviço responsável pela criação, consulta e atualização de notificações in-app dos usuários.
 * Permite enviar notificações para um usuário específico, para um e-mail ou para todos os
 * usuários que possuem determinada role.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepo;
    private final UserRepository         userRepo;
    private final UserRoleRepository     userRoleRepo;
    private final RoleRepository         roleRepo;

    // ── Create ────────────────────────────────────────────────────────────────

    /**
     * Cria uma notificação para um usuário identificado pelo seu UUID.
     *
     * @param userId UUID do usuário destinatário
     * @param type   tipo da notificação
     * @param title  título da notificação
     * @param body   corpo/mensagem da notificação
     * @param link   link opcional para redirecionamento (pode ser {@code null})
     * @throws com.domanitech.accountability.shared.exception.http.NotFoundException
     *         se o usuário não for encontrado
     */
    @Transactional
    public void createForUser(UUID userId, NotificationType type,
                              String title, String body, String link) {
        UserEntity user = userRepo.findById(userId)
                .orElseThrow(() -> new NotFoundException("Usuário não encontrado: " + userId));
        save(user, type, title, body, link);
    }

    /**
     * Cria uma notificação para o usuário identificado pelo e-mail informado.
     * Caso o usuário não seja encontrado, a notificação é descartada e um aviso é registrado em log.
     *
     * @param email e-mail do usuário destinatário
     * @param type  tipo da notificação
     * @param title título da notificação
     * @param body  corpo/mensagem da notificação
     * @param link  link opcional para redirecionamento (pode ser {@code null})
     */
    @Transactional
    public void createForEmail(String email, NotificationType type,
                               String title, String body, String link) {
        userRepo.findByEmail(email).ifPresentOrElse(
                user -> save(user, type, title, body, link),
                () -> log.warn("Notificação descartada — usuário não encontrado para e-mail: {}", email)
        );
    }

    /**
     * Envia uma notificação para todos os usuários que possuem a role informada.
     * Caso a role não exista ou nenhum usuário esteja associado a ela, um aviso é registrado em log.
     *
     * @param roleName nome da role (ex.: "ADMIN", "REVIEWER")
     * @param type     tipo da notificação
     * @param title    título da notificação
     * @param body     corpo/mensagem da notificação
     * @param link     link opcional para redirecionamento (pode ser {@code null})
     */
    @Transactional
    public void createForRole(String roleName, NotificationType type,
                              String title, String body, String link) {
        roleRepo.findByName(roleName).ifPresentOrElse(role -> {
            List<UserRoleEntity> assignments = userRoleRepo.findAll().stream()
                    .filter(ur -> ur.getRole().getId().equals(role.getId()))
                    .toList();

            if (assignments.isEmpty()) {
                log.warn("Nenhum usuário encontrado com role '{}' para notificação", roleName);
                return;
            }
            assignments.forEach(ur -> save(ur.getUser(), type, title, body, link));
            log.info("Notificação '{}' enviada para {} usuário(s) com role '{}'",
                    type, assignments.size(), roleName);
        }, () -> log.warn("Role '{}' não encontrada — notificação ignorada", roleName));
    }

    // ── Read ──────────────────────────────────────────────────────────────────

    /**
     * Lista as notificações do usuário identificado pelo e-mail, ordenadas da mais recente para a mais antiga.
     *
     * @param email e-mail do usuário autenticado
     * @param page  número da página (base 0)
     * @param size  quantidade de itens por página
     * @return página de {@link NotificationResponse}
     * @throws com.domanitech.accountability.shared.exception.http.NotFoundException
     *         se o usuário não for encontrado
     */
    @Transactional(readOnly = true)
    public Page<NotificationResponse> list(String email, int page, int size) {
        UserEntity user = userRepo.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("Usuário não encontrado: " + email));
        return notificationRepo
                .findByUser_IdOrderByCreatedAtDesc(user.getId(), PageRequest.of(page, size))
                .map(this::toResponse);
    }

    /**
     * Retorna a quantidade de notificações não lidas do usuário identificado pelo e-mail.
     * Retorna {@code 0} se o usuário não for encontrado.
     *
     * @param email e-mail do usuário autenticado
     * @return número de notificações não lidas
     */
    @Transactional(readOnly = true)
    public long countUnread(String email) {
        return userRepo.findByEmail(email)
                .map(u -> notificationRepo.countByUser_IdAndReadFalse(u.getId()))
                .orElse(0L);
    }

    // ── Update ────────────────────────────────────────────────────────────────

    /**
     * Marca uma notificação específica como lida, garantindo que ela pertence ao usuário autenticado.
     *
     * @param notificationId UUID da notificação a ser marcada como lida
     * @param email          e-mail do usuário autenticado
     * @return {@link NotificationResponse} atualizado
     * @throws com.domanitech.accountability.shared.exception.http.NotFoundException
     *         se o usuário ou a notificação não forem encontrados
     */
    @Transactional
    public NotificationResponse markAsRead(UUID notificationId, String email) {
        UserEntity user = userRepo.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("Usuário não encontrado"));
        NotificationEntity n = notificationRepo
                .findByIdAndUser_Id(notificationId, user.getId())
                .orElseThrow(() -> new NotFoundException("Notificação não encontrada: " + notificationId));
        n.setRead(true);
        return toResponse(notificationRepo.save(n));
    }

    /**
     * Marca todas as notificações do usuário identificado pelo e-mail como lidas.
     * Caso o usuário não seja encontrado, a operação é silenciosamente ignorada.
     *
     * @param email e-mail do usuário autenticado
     */
    @Transactional
    public void markAllAsRead(String email) {
        userRepo.findByEmail(email).ifPresent(user ->
                notificationRepo.markAllReadByUserId(user.getId()));
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private void save(UserEntity user, NotificationType type,
                      String title, String body, String link) {
        notificationRepo.save(NotificationEntity.builder()
                .user(user)
                .type(type)
                .title(title)
                .body(body)
                .link(link)
                .build());
    }

    private NotificationResponse toResponse(NotificationEntity n) {
        return new NotificationResponse(
                n.getId(),
                n.getType(),
                n.getTitle(),
                n.getBody(),
                n.getLink(),
                n.isRead(),
                n.getCreatedAt()
        );
    }
}
