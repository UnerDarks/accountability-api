package com.domanitech.accountability.modules.workflow.runtime.request;

import jakarta.validation.constraints.NotEmpty;
import java.util.List;
import java.util.UUID;

public record StartApprovalRequest(
        @NotEmpty(message = "At least one approver is required")
        List<UUID> approverIds
) {}
