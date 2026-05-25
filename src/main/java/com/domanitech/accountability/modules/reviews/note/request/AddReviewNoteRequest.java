package com.domanitech.accountability.modules.reviews.note.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AddReviewNoteRequest(
        @NotBlank(message = "O conteúdo da anotação não pode ser vazio")
        @Size(max = 1000, message = "A anotação não pode ultrapassar 1000 caracteres")
        String content
) {}
