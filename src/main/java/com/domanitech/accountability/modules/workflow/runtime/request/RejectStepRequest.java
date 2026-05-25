package com.domanitech.accountability.modules.workflow.runtime.request;

import jakarta.validation.constraints.NotBlank;

public record RejectStepRequest(
        @NotBlank String comment
) {}
