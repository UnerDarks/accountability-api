package com.domanitech.accountability.modules.support.request;

import com.domanitech.accountability.modules.support.enums.TicketCategory;
import com.domanitech.accountability.modules.support.enums.TicketPriority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateTicketRequest(

        @NotBlank(message = "Assunto é obrigatório")
        @Size(max = 200, message = "Assunto deve ter no máximo 200 caracteres")
        String subject,

        @NotNull(message = "Categoria é obrigatória")
        TicketCategory category,

        TicketPriority priority,

        @NotBlank(message = "Descrição é obrigatória")
        @Size(min = 10, max = 2000, message = "Descrição deve ter entre 10 e 2000 caracteres")
        String description
) {}
