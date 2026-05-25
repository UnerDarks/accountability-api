package com.domanitech.accountability.modules.accountabilities.organize.request;

import com.domanitech.accountability.modules.accountabilities.organize.enums.OrganizeStrategy;
import jakarta.validation.constraints.NotNull;

public record AutoOrganizeRequest(
        @NotNull OrganizeStrategy strategy
) {}
