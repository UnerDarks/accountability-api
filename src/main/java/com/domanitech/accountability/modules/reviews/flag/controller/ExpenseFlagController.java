package com.domanitech.accountability.modules.reviews.flag.controller;

import com.domanitech.accountability.modules.reviews.flag.request.CreateFlagRequest;
import com.domanitech.accountability.modules.reviews.flag.response.ExpenseFlagResponse;
import com.domanitech.accountability.modules.reviews.flag.service.ExpenseFlagService;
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
 * Controlador REST que expõe os endpoints de sinalização de despesas.
 * Permite criar e listar flags associadas a uma despesa específica,
 * indicando irregularidades ou pontos de atenção identificados durante a revisão.
 */
@Tag(name = "Sinalizações de Despesas", description = "Criação e consulta de sinalizações de irregularidades ou pontos de atenção em despesas")
@RestController
@RequestMapping("/expenses/{expenseId}/flags")
@RequiredArgsConstructor
public class ExpenseFlagController {

    private final ExpenseFlagService service;

    /**
     * Cria uma nova sinalização para uma despesa específica.
     *
     * @param expenseId ID da despesa a ser sinalizada
     * @param request   dados da sinalização (tipo, severidade e descrição)
     * @param user      usuário autenticado que está criando a flag
     * @return dados da sinalização criada com status 201 Created
     */
    @Operation(summary = "Criar sinalização", description = "Cria uma nova sinalização de irregularidade ou ponto de atenção para uma despesa")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Sinalização criada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Despesa não encontrada")
    })
    @PreAuthorize("hasAuthority('EXPENSE:FLAG:CREATE')")
    @PostMapping
    public ResponseEntity<ExpenseFlagResponse> createFlag(
            @PathVariable UUID expenseId,
            @Valid @RequestBody CreateFlagRequest request,
            @AuthenticationPrincipal UserDetails user
    ) {
        ExpenseFlagResponse response = service.createFlag(
                expenseId,
                request.type(),
                request.severity(),
                request.description(),
                user.getUsername()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Lista todas as sinalizações associadas a uma despesa específica.
     *
     * @param expenseId ID da despesa cujas flags serão listadas
     * @return lista de sinalizações da despesa
     */
    @Operation(summary = "Listar sinalizações da despesa", description = "Retorna todas as sinalizações associadas a uma despesa específica")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Sinalizações retornadas com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Despesa não encontrada")
    })
    @PreAuthorize("hasAuthority('EXPENSE:FLAG:READ')")
    @GetMapping
    public ResponseEntity<List<ExpenseFlagResponse>> getFlagsByExpense(
            @PathVariable UUID expenseId
    ) {
        return ResponseEntity.ok(service.getFlagsByExpense(expenseId));
    }
}
