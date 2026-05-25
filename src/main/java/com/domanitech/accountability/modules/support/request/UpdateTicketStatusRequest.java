package com.domanitech.accountability.modules.support.request;

import com.domanitech.accountability.modules.support.enums.TicketStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateTicketStatusRequest(

        @NotNull(message = "Status é obrigatório")
        TicketStatus status,

        String assignedTo,

        String resolution
) {}
