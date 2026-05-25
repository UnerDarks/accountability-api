package com.domanitech.accountability.modules.identity.authentication.controller;

import com.domanitech.accountability.modules.identity.authentication.request.TotpCodeRequest;
import com.domanitech.accountability.modules.identity.authentication.response.AdminTokenResponse;
import com.domanitech.accountability.modules.identity.authentication.response.TotpSetupResponse;
import com.domanitech.accountability.modules.identity.authentication.response.TotpStatusResponse;
import com.domanitech.accountability.modules.identity.authentication.security.JwtUtil;
import com.domanitech.accountability.modules.identity.authentication.service.TotpService;
import com.domanitech.accountability.modules.identity.user.repository.UserRepository;
import com.domanitech.accountability.modules.identity.user.repository.UserRoleRepository;
import com.domanitech.accountability.shared.exception.http.NotFoundException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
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

/**
 * Controller responsável pelos endpoints administrativos de autenticação de dois fatores (TOTP),
 * permitindo configurar, confirmar e verificar o OTP para emissão de tokens de acesso administrativo.
 */
@Tag(name = "Autenticação Administrativa (TOTP)", description = "Configuração e verificação de autenticação de dois fatores para acesso administrativo")
@RestController
@RequestMapping("/auth/admin")
@RequiredArgsConstructor
public class AdminAuthController {

    private final TotpService totpService;
    private final JwtUtil jwtUtil;
    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;

    /**
     * Retorna o status do TOTP do usuário autenticado, indicando se está habilitado,
     * e lista as roles associadas a ele.
     * Requer a permissão {@code AUTH:TOTP:READ}.
     *
     * @param principal detalhes do usuário autenticado injetado pelo Spring Security
     * @return {@link TotpStatusResponse} com o status de ativação do TOTP e as roles do usuário
     * @throws NotFoundException se o usuário autenticado não for encontrado no banco de dados
     */
    @Operation(summary = "Status do TOTP", description = "Retorna se o TOTP está habilitado e as roles do usuário autenticado")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Status retornado com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Usuário não encontrado")
    })
    @PreAuthorize("hasAuthority('AUTH:TOTP:READ')")
    @GetMapping("/totp/status")
    public ResponseEntity<TotpStatusResponse> getTotpStatus(
            @AuthenticationPrincipal UserDetails principal
    ) {
        boolean enabled = totpService.isTotpEnabled(principal.getUsername());
        var user = userRepository.findByEmail(principal.getUsername())
                .orElseThrow(() -> new NotFoundException("Usuário não encontrado."));
        List<String> roles = userRoleRepository.findByUser_Id(user.getId()).stream()
                .map(ur -> ur.getRole().getName())
                .toList();
        return ResponseEntity.ok(new TotpStatusResponse(enabled, roles));
    }

    /**
     * Gera um novo segredo TOTP e retorna o QR code em Base64 para ser escaneado pelo aplicativo autenticador.
     * O TOTP não é habilitado até que o usuário confirme com um código válido.
     * Requer a permissão {@code AUTH:TOTP:MANAGE}.
     *
     * @param principal detalhes do usuário autenticado injetado pelo Spring Security
     * @return {@link TotpSetupResponse} contendo o URI do QR code e o segredo gerado
     */
    @Operation(summary = "Configurar TOTP", description = "Gera um novo segredo TOTP e retorna o QR code para escaneamento")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "QR code gerado com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    @PreAuthorize("hasAuthority('AUTH:TOTP:MANAGE')")
    @PostMapping("/totp/setup")
    public ResponseEntity<TotpSetupResponse> setupTotp(
            @AuthenticationPrincipal UserDetails principal
    ) {
        TotpService.TotpSetupResult result = totpService.setupTotp(principal.getUsername());
        return ResponseEntity.ok(new TotpSetupResponse(result.qrCodeUri(), result.secret()));
    }

    /**
     * Confirma a configuração do TOTP verificando o primeiro código fornecido pelo aplicativo autenticador,
     * habilita o TOTP para o usuário e retorna um admin token JWT de curta duração.
     * Requer a permissão {@code AUTH:TOTP:MANAGE}.
     *
     * @param principal detalhes do usuário autenticado injetado pelo Spring Security
     * @param request   objeto contendo o código OTP de 6 dígitos a ser verificado
     * @return {@link AdminTokenResponse} contendo o admin token JWT gerado
     */
    @Operation(summary = "Confirmar TOTP", description = "Confirma o setup do TOTP com o primeiro código e emite um admin token JWT")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "TOTP confirmado e admin token emitido"),
        @ApiResponse(responseCode = "401", description = "Código OTP inválido"),
        @ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    @PreAuthorize("hasAuthority('AUTH:TOTP:MANAGE')")
    @PostMapping("/totp/confirm")
    public ResponseEntity<AdminTokenResponse> confirmTotp(
            @AuthenticationPrincipal UserDetails principal,
            @RequestBody @Valid TotpCodeRequest request
    ) {
        totpService.confirmTotp(principal.getUsername(), request.code());
        String adminToken = jwtUtil.generateAdminToken(principal.getUsername());
        return ResponseEntity.ok(new AdminTokenResponse(adminToken));
    }

    /**
     * Verifica o código OTP de um administrador que já possui o TOTP habilitado e,
     * em caso de sucesso, emite um admin token JWT de curta duração (8h) para elevação de privilégios.
     * Requer a permissão {@code AUTH:TOTP:MANAGE}.
     *
     * @param principal detalhes do usuário autenticado injetado pelo Spring Security
     * @param request   objeto contendo o código OTP de 6 dígitos a ser verificado
     * @return {@link AdminTokenResponse} contendo o admin token JWT gerado
     */
    @Operation(summary = "Verificar TOTP", description = "Verifica o código OTP e emite um admin token JWT de curta duração para elevação de privilégios")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "OTP válido e admin token emitido"),
        @ApiResponse(responseCode = "401", description = "Código OTP inválido"),
        @ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    @PreAuthorize("hasAuthority('AUTH:TOTP:MANAGE')")
    @PostMapping("/totp/verify")
    public ResponseEntity<AdminTokenResponse> verifyTotp(
            @AuthenticationPrincipal UserDetails principal,
            @RequestBody @Valid TotpCodeRequest request
    ) {
        totpService.verifyTotp(principal.getUsername(), request.code());
        String adminToken = jwtUtil.generateAdminToken(principal.getUsername());
        return ResponseEntity.ok(new AdminTokenResponse(adminToken));
    }
}
