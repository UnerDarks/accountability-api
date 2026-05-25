package com.domanitech.accountability.modules.identity.authentication.response;

public record LoginResponse(
        String accessToken,
        String refreshToken
) {
}
