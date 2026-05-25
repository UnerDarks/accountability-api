package com.domanitech.accountability.modules.identity.authentication.request;

public record LoginRequest (
        String email,
        String password
) {}
