package com.domanitech.accountability.modules.help.controller;

import com.domanitech.accountability.modules.help.request.CreateHelpArticleRequest;
import com.domanitech.accountability.modules.help.request.UpdateHelpArticleRequest;
import com.domanitech.accountability.modules.help.response.HelpArticleResponse;
import com.domanitech.accountability.modules.help.service.HelpArticleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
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
 * Controller REST para gerenciamento dos artigos da central de ajuda.
 * O endpoint de artigos publicados é público; as demais operações exigem permissões específicas do módulo SUPPORT.
 */
@Tag(name = "Central de Ajuda", description = "Gerenciamento de artigos da central de ajuda: publicados são públicos, demais operações exigem permissão")
@RestController
@RequestMapping("/help/articles")
@RequiredArgsConstructor
public class HelpArticleController {

    private final HelpArticleService service;

    /**
     * Retorna todos os artigos publicados da central de ajuda, sem exigir autenticação.
     *
     * @return lista de {@link HelpArticleResponse} com os artigos publicados
     */
    @Operation(summary = "Listar artigos publicados", description = "Retorna todos os artigos publicados da central de ajuda (endpoint público)", security = {})
    @ApiResponse(responseCode = "200", description = "Artigos publicados retornados com sucesso")
    @GetMapping("/published")
    public ResponseEntity<List<HelpArticleResponse>> listPublished() {
        return ResponseEntity.ok(service.listPublished());
    }

    /**
     * Retorna todos os artigos (publicados e rascunhos). Requer permissão {@code SUPPORT:ARTICLE:READ}.
     *
     * @return lista de {@link HelpArticleResponse} com todos os artigos
     */
    @Operation(summary = "Listar todos os artigos", description = "Retorna todos os artigos incluindo rascunhos")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Artigos retornados com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    @GetMapping
    @PreAuthorize("hasAuthority('SUPPORT:ARTICLE:READ')")
    public ResponseEntity<List<HelpArticleResponse>> listAll() {
        return ResponseEntity.ok(service.listAll());
    }

    /**
     * Busca um artigo pelo seu identificador único. Requer permissão {@code SUPPORT:ARTICLE:READ}.
     *
     * @param id UUID do artigo
     * @return {@link HelpArticleResponse} com os dados do artigo
     */
    @Operation(summary = "Buscar artigo por ID", description = "Retorna um artigo pelo identificador")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Artigo encontrado"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Artigo não encontrado")
    })
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('SUPPORT:ARTICLE:READ')")
    public ResponseEntity<HelpArticleResponse> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(service.findById(id));
    }

    /**
     * Cria um novo artigo na central de ajuda. Requer permissão {@code SUPPORT:ARTICLE:CREATE}.
     *
     * @param request dados do artigo a ser criado (validados por Bean Validation)
     * @return {@link HelpArticleResponse} com os dados do artigo criado, com status 201 Created
     */
    @Operation(summary = "Criar artigo", description = "Cria um novo artigo na central de ajuda")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Artigo criado com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    @PostMapping
    @PreAuthorize("hasAuthority('SUPPORT:ARTICLE:CREATE')")
    public ResponseEntity<HelpArticleResponse> create(@Valid @RequestBody CreateHelpArticleRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    /**
     * Atualiza os dados de um artigo existente. Requer permissão {@code SUPPORT:ARTICLE:UPDATE}.
     *
     * @param id      UUID do artigo a ser atualizado
     * @param request dados atualizados do artigo (validados por Bean Validation)
     * @return {@link HelpArticleResponse} com os dados atualizados
     */
    @Operation(summary = "Atualizar artigo", description = "Atualiza os dados de um artigo existente")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Artigo atualizado com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Artigo não encontrado")
    })
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('SUPPORT:ARTICLE:UPDATE')")
    public ResponseEntity<HelpArticleResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateHelpArticleRequest request) {
        return ResponseEntity.ok(service.update(id, request));
    }

    /**
     * Remove permanentemente um artigo da central de ajuda. Requer permissão {@code SUPPORT:ARTICLE:DELETE}.
     *
     * @param id UUID do artigo a ser excluído
     * @return resposta sem conteúdo (204 No Content)
     */
    @Operation(summary = "Excluir artigo", description = "Remove permanentemente um artigo da central de ajuda")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Artigo removido com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Artigo não encontrado")
    })
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('SUPPORT:ARTICLE:DELETE')")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
