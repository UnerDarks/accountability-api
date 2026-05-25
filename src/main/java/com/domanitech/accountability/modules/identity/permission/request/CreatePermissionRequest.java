package com.domanitech.accountability.modules.identity.permission.request;


import lombok.Builder;

@Builder
public record CreatePermissionRequest (
    String module,
    String resource,
    String action
    )
{}