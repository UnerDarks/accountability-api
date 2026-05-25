package com.domanitech.accountability.modules.notification.controller;

import com.domanitech.accountability.modules.notification.response.NotificationResponse;
import com.domanitech.accountability.modules.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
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
import java.util.UUID;

/**
 * Controller REST responsável pelo gerenciamento de notificações in-app do usuário autenticado.
 * Permite listar, contar não lidas e marcar notificações como lidas.
 */
@Tag(name = "Notificações", description = "Gerenciamento de notificações in-app: listagem, contagem de não lidas e marcação como lida")
@RestController
@RequestMapping("/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService service;

    /**
     * Lista as notificações do usuário autenticado, ordenadas da mais recente para a mais antiga.
     *
     * @param principal usuário autenticado
     * @param page      número da página (padrão: 0)
     * @param size      quantidade de itens por página (padrão: 20)
     * @return página de {@link NotificationResponse}
     */
    @Operation(summary = "Listar notificações", description = "Retorna as notificações do usuário autenticado paginadas, ordenadas da mais recente para a mais antiga")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Notificações retornadas com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    @PreAuthorize("hasAuthority('IDENTITY:PROFILE:READ')")
    @GetMapping
    public ResponseEntity<Page<NotificationResponse>> list(
            @AuthenticationPrincipal UserDetails principal,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(service.list(principal.getUsername(), page, size));
    }

    /**
     * Retorna a quantidade de notificações não lidas do usuário autenticado.
     * Utilizado pelo badge do sino de notificações no frontend.
     *
     * @param principal usuário autenticado
     * @return número de notificações não lidas
     */
    @Operation(summary = "Contar notificações não lidas", description = "Retorna a quantidade de notificações não lidas para o badge do sino")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Contagem retornada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    @PreAuthorize("hasAuthority('IDENTITY:PROFILE:READ')")
    @GetMapping("/unread-count")
    public ResponseEntity<Long> unreadCount(
            @AuthenticationPrincipal UserDetails principal
    ) {
        return ResponseEntity.ok(service.countUnread(principal.getUsername()));
    }

    /**
     * Marca uma notificação específica como lida, verificando que pertence ao usuário autenticado.
     *
     * @param id        UUID da notificação a ser marcada como lida
     * @param principal usuário autenticado
     * @return {@link NotificationResponse} atualizado
     */
    @Operation(summary = "Marcar notificação como lida", description = "Marca uma notificação específica como lida")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Notificação marcada como lida"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão ou notificação não pertence ao usuário"),
        @ApiResponse(responseCode = "404", description = "Notificação não encontrada")
    })
    @PreAuthorize("hasAuthority('IDENTITY:PROFILE:READ')")
    @PatchMapping("/{id}/read")
    public ResponseEntity<NotificationResponse> markAsRead(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return ResponseEntity.ok(service.markAsRead(id, principal.getUsername()));
    }

    /**
     * Marca todas as notificações do usuário autenticado como lidas.
     *
     * @param principal usuário autenticado
     * @return resposta sem conteúdo (204 No Content)
     */
    @Operation(summary = "Marcar todas como lidas", description = "Marca todas as notificações do usuário autenticado como lidas")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Todas notificações marcadas como lidas"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    @PreAuthorize("hasAuthority('IDENTITY:PROFILE:READ')")
    @PatchMapping("/read-all")
    public ResponseEntity<Void> markAllAsRead(
            @AuthenticationPrincipal UserDetails principal
    ) {
        service.markAllAsRead(principal.getUsername());
        return ResponseEntity.noContent().build();
    }
}
