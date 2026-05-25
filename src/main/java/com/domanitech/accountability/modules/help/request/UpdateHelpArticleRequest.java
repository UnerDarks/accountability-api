package com.domanitech.accountability.modules.help.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateHelpArticleRequest(
        @NotBlank @Size(max = 200) String title,
        @NotBlank String content,
        @Size(max = 80) String category,
        boolean published,
        int displayOrder
) {}
