package com.fitness.aiservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record GeneratePlanRequest(
        @NotBlank @Size(min = 1, max = 200) String planName,
        @Size(max = 1000) String additionalNotes,
        @Pattern(regexp = "^(BEGINNER|INTERMEDIATE|ADVANCED)$", message = "Invalid experience level override")
        String experienceLevelOverride
) { }