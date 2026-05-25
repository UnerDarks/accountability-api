package com.domanitech.accountability.modules.identity.access.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record RequestAccessDTO(

        @NotBlank
        String username,

        @Email
        @NotBlank
        String email,

        String role,

        @NotBlank
        String justification
) {}