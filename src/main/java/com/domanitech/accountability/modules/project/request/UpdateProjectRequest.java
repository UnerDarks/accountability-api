package com.domanitech.accountability.modules.project.request;

import com.domanitech.accountability.modules.project.enums.ProjectStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record UpdateProjectRequest(
        @NotBlank @Size(max = 150) String name,
        @Size(max = 500)           String description,
        ProjectStatus              status,
        @Size(max = 150)           String responsibleName,
        @Size(max = 150)           String responsibleEmail,
        LocalDate                  startDate,
        LocalDate                  endDate,
        BigDecimal                 budget
) {}
