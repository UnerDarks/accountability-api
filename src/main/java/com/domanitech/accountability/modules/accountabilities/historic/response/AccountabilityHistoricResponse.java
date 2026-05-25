package com.domanitech.accountability.modules.accountabilities.historic.response;

import com.domanitech.accountability.modules.accountabilities.core.enums.AccountabilityStatus;
import lombok.Builder;

import java.time.Instant;
import java.util.UUID;

@Builder
public record AccountabilityHistoricResponse(
        UUID id,

        /** Status anterior (null = criação da prestação) */
        AccountabilityStatus fromStatus,

        /** Status resultante */
        AccountabilityStatus toStatus,

        /** UUID do ator (null para eventos do sistema) */
        UUID actorId,

        /** Nome do ator: username ou "Sistema" */
        String actorName,

        /** Papel: "Sistema" | "Usuário" | "Revisor" | "Aprovador" */
        String actorRole,

        /** Comentário ou motivo opcional */
        String note,

        Instant createdAt
) {}
