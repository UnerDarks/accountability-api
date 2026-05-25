package com.domanitech.accountability.modules.identity.user.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
    @NotBlank @Size(max = 100) String username,
    @Size(max = 20) String phone
) {}
