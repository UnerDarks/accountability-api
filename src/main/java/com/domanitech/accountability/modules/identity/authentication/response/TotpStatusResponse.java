package com.domanitech.accountability.modules.identity.authentication.response;

import java.util.List;

public record TotpStatusResponse(
        boolean enabled,
        List<String> roles
) {}
