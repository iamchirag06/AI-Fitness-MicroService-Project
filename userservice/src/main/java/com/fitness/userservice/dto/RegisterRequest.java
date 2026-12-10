package com.fitness.userservice.dto;

import com.fitness.userservice.model.ExperienceLevel;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(min = 8, max = 72) String password,
        @NotBlank @Size(max = 80) String firstName,
        @NotBlank @Size(max = 80) String lastName,
        @Size(max = 1000) String goals,
        ExperienceLevel experienceLevel,
        @Size(max = 1000) String availableEquipment,
        @Size(max = 1000) String preferences
) { }
