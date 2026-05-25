package com.domanitech.accountability.modules.identity.user.response;

import java.util.List;
import java.util.UUID;

public record UserResponse(
        UUID id,
        String username,
        String email,
        String phone,
        List<String> roles
) {}
