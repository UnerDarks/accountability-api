package com.domanitech.accountability.modules.identity.user.request;

import java.util.UUID;

public record AssignRoleRequest(
        UUID roleId
) {
}
