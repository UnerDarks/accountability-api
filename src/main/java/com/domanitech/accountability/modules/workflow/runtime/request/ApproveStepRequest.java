package com.domanitech.accountability.modules.workflow.runtime.request;

import jakarta.validation.constraints.NotBlank;

public record ApproveStepRequest(
        @NotBlank String signingPassword,
        String comment
) {}
