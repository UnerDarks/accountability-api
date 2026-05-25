package com.domanitech.accountability.modules.accountabilities.comment.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AddCommentRequest(

        @NotBlank(message = "Comentário não pode ser vazio")
        @Size(max = 2000, message = "Comentário não pode exceder 2000 caracteres")
        String content
) {}
