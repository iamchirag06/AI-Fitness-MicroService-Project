package com.fitness.userservice.dto;

import com.fitness.userservice.model.ExperienceLevel;
import jakarta.validation.constraints.Size;

public record FitnessProfileRequest(
        @Size(max = 1000) String goals,
        ExperienceLevel experienceLevel,
        @Size(max = 1000) String availableEquipment,
        @Size(max = 1000) String preferences
) { }
