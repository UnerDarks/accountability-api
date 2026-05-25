package com.domanitech.accountability.modules.identity.authentication.response;

public record TotpSetupResponse(
        String qrCodeUri,
        String secret
) {}
