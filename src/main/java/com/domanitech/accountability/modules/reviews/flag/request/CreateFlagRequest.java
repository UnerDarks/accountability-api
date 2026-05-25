package com.domanitech.accountability.modules.reviews.flag.request;

import com.domanitech.accountability.modules.reviews.flag.enums.FlagSeverity;
import com.domanitech.accountability.modules.reviews.flag.enums.FlagType;
import jakarta.validation.constraints.NotNull;

public record CreateFlagRequest(
        @NotNull FlagType type,
        @NotNull FlagSeverity severity,
        String description
) {
}
