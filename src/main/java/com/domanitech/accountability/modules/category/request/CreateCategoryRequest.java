package com.domanitech.accountability.modules.category.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Builder;

@Builder
public record CreateCategoryRequest(
        @NotBlank @Size(max = 150) String name,
        @Size(max = 255)           String description
) {}
