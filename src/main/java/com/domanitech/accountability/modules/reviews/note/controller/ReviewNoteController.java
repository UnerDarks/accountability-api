package com.domanitech.accountability.modules.reviews.note.controller;

import com.domanitech.accountability.modules.reviews.note.request.AddReviewNoteRequest;
import com.domanitech.accountability.modules.reviews.note.response.ReviewNoteResponse;
import com.domanitech.accountability.modules.reviews.note.service.ReviewNoteService;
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
 * Controlador REST que expõe os endpoints de anotações de revisão.
 * Permite listar, adicionar e remover notas internas associadas a um ciclo de revisão específico.
 */
@Tag(name = "Anotações de Revisão", description = "Gerenciamento de anotações internas de ciclos de revisão: listar, adicionar e remover")
@RestController
@RequestMapping("/accountabilities/reviews")
@RequiredArgsConstructor
public class ReviewNoteController {

    private final ReviewNoteService noteService;

    /**
     * Lista todas as anotações de um ciclo de revisão, ordenadas cronologicamente.
     *
     * @param reviewId ID do ciclo de revisão
     * @return lista de anotações do ciclo
     */
    @Operation(summary = "Listar anotações do ciclo", description = "Retorna todas as anotações de um ciclo de revisão em ordem cronológica")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Anotações retornadas com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Ciclo de revisão não encontrado")
    })
    @PreAuthorize("hasAuthority('REVIEW:NOTE:READ')")
    @GetMapping("/{reviewId}/notes")
    public ResponseEntity<List<ReviewNoteResponse>> getNotes(
            @PathVariable UUID reviewId
    ) {
        return ResponseEntity.ok(noteService.getNotes(reviewId));
    }

    /**
     * Adiciona uma nova anotação ao ciclo de revisão informado.
     *
     * @param reviewId ID do ciclo de revisão
     * @param request  dados da anotação a ser criada (conteúdo)
     * @param user     usuário autenticado que será o autor da nota
     * @return dados da anotação criada com status 201 Created
     */
    @Operation(summary = "Adicionar anotação", description = "Adiciona uma nova anotação interna ao ciclo de revisão informado")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Anotação criada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Ciclo de revisão não encontrado")
    })
    @PreAuthorize("hasAuthority('REVIEW:NOTE:CREATE')")
    @PostMapping("/{reviewId}/notes")
    public ResponseEntity<ReviewNoteResponse> addNote(
            @PathVariable UUID reviewId,
            @RequestBody @Valid AddReviewNoteRequest request,
            @AuthenticationPrincipal UserDetails user
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(noteService.addNote(reviewId, request, user.getUsername()));
    }

    /**
     * Remove uma anotação de um ciclo de revisão.
     *
     * @param reviewId ID do ciclo de revisão ao qual a nota pertence
     * @param noteId   ID da anotação a ser removida
     * @return resposta 204 No Content em caso de sucesso
     */
    @Operation(summary = "Remover anotação", description = "Remove uma anotação interna de um ciclo de revisão")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Anotação removida com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "403", description = "Sem permissão"),
        @ApiResponse(responseCode = "404", description = "Ciclo de revisão ou anotação não encontrado")
    })
    @PreAuthorize("hasAuthority('REVIEW:NOTE:DELETE')")
    @DeleteMapping("/{reviewId}/notes/{noteId}")
    public ResponseEntity<Void> deleteNote(
            @PathVariable UUID reviewId,
            @PathVariable UUID noteId
    ) {
        noteService.deleteNote(reviewId, noteId);
        return ResponseEntity.noContent().build();
    }
}
