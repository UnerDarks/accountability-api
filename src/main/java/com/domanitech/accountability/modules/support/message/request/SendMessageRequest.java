package com.domanitech.accountability.modules.support.message.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SendMessageRequest(

        @NotBlank(message = "Mensagem não pode ser vazia")
        @Size(max = 2000, message = "Mensagem deve ter no máximo 2000 caracteres")
        String content
) {}
