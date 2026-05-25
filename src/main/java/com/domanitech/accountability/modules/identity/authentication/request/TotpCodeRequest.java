package com.domanitech.accountability.modules.identity.authentication.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record TotpCodeRequest(
        @NotBlank(message = "Código OTP obrigatório")
        @Pattern(regexp = "\\d{6}", message = "Código OTP deve ter 6 dígitos")
        String code
) {}
