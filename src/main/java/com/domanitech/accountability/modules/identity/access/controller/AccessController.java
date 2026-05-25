package com.domanitech.accountability.modules.identity.access.controller;

import com.domanitech.accountability.modules.identity.access.request.ApproveAccessRequest;
import com.domanitech.accountability.modules.identity.access.request.RejectAccessRequest;
import com.domanitech.accountability.modules.identity.access.request.RequestAccessDTO;
import com.domanitech.accountability.modules.identity.access.response.AccessResponse;
import com.domanitech.accountability.modules.identity.access.service.AccessService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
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
 * Controller responsável pelos endpoints de solicitação de acesso ao sistema,
 * expondo um endpoint público para envio de requisições e endpoints administrativos
 * para listagem, aprovação e rejeição de solicitações.
 */
@Tag(name = "Solicitações de Acesso", description = "Envio e gestão administrativa de solicitações de acesso ao sistema")
@RestController
@RequestMapping("/request-access")
@RequiredArgsConstructor
public class AccessController {

    private final AccessService service;

    /**
     * Envia uma nova solicitação de acesso ao sistema. Endpoint público, não requer autenticação.
     *
     * @param dto dados da solicitação (username, e-mail, justificativa e role desejada)
     * @return resposta vazia com status HTTP 204
     */
    @Operation(summary = "Solicitar acesso", description = "Envia uma solicitação de acesso ao sistema (endpoint público)", security = {})
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Solicitação enviada com sucesso"),
        @ApiResponse(responseCode = "409", description = "Já existe solicitação pendente para este e-mail")
    })
    // Public — anyone can submit an access request
    @PostMapping
    public ResponseEntity<Void> requestAccess(@Valid @RequestBody RequestAccessDTO dto) {
        service.createRequestAccess(dto);
        return ResponseEntity.noContent().build();
    }

    /**
     * Lista todas as solicitações de acesso ordenadas da mais recente para a mais antiga.
     * Requer a permissão {@code AUTH:REQUEST_ACCESS:READ}.
     *
     * @return lista de {@link AccessResponse} com todas as solicitações
     */
    @Operation(summary = "Listar solicitações de acesso", description = "Retorna todas as solicitações de acesso ordenadas da mais recente para a mais antiga")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Lista retornada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    // Admin only — view all requests
    @GetMapping
    @PreAuthorize("hasAuthority('AUTH:REQUEST_ACCESS:READ')")
    public ResponseEntity<List<AccessResponse>> listAll() {
        return ResponseEntity.ok(service.listAll());
    }

    /**
     * Lista apenas as solicitações de acesso com status pendente.
     * Requer a permissão {@code AUTH:REQUEST_ACCESS:READ}.
     *
     * @return lista de {@link AccessResponse} com as solicitações pendentes
     */
    @Operation(summary = "Listar solicitações pendentes", description = "Retorna apenas as solicitações de acesso com status pendente")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Lista retornada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    // Admin only — view only pending requests
    @GetMapping("/pending")
    @PreAuthorize("hasAuthority('AUTH:REQUEST_ACCESS:READ')")
    public ResponseEntity<List<AccessResponse>> listPending() {
        return ResponseEntity.ok(service.listPending());
    }

    /**
     * Aprova uma solicitação de acesso, provisionando o usuário e atribuindo a role indicada.
     * Requer a permissão {@code AUTH:REQUEST_ACCESS:APPROVE}.
     *
     * @param id   UUID da solicitação a ser aprovada
     * @param body objeto opcional contendo o UUID da role a ser atribuída (usa role padrão se ausente)
     * @return resposta vazia com status HTTP 204
     */
    @Operation(summary = "Aprovar solicitação", description = "Aprova uma solicitação de acesso e provisiona o usuário com a role indicada")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Solicitação aprovada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Solicitação não encontrada")
    })
    // Admin only — approve / reject
    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAuthority('AUTH:REQUEST_ACCESS:APPROVE')")
    public ResponseEntity<Void> approve(
            @PathVariable UUID id,
            @RequestBody(required = false) ApproveAccessRequest body
    ) {
        UUID roleId = body != null ? body.roleId() : null;
        service.approveRequestAccess(id, roleId);
        return ResponseEntity.noContent().build();
    }

    /**
     * Rejeita uma solicitação de acesso com um motivo opcional.
     * Requer a permissão {@code AUTH:REQUEST_ACCESS:REJECT}.
     *
     * @param id      UUID da solicitação a ser rejeitada
     * @param request objeto opcional contendo o motivo da rejeição
     * @return resposta vazia com status HTTP 204
     */
    @Operation(summary = "Rejeitar solicitação", description = "Rejeita uma solicitação de acesso com motivo opcional")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Solicitação rejeitada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Solicitação não encontrada")
    })
    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAuthority('AUTH:REQUEST_ACCESS:REJECT')")
    public ResponseEntity<Void> reject(
            @PathVariable UUID id,
            @RequestBody(required = false) RejectAccessRequest request
    ) {
        String reason = request != null ? request.reason() : null;
        service.rejectRequestAccess(id, reason);
        return ResponseEntity.noContent().build();
    }
}
