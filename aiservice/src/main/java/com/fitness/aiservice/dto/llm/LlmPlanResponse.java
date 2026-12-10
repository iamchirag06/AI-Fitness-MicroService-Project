package com.fitness.aiservice.dto.llm;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.util.List;

public record LlmPlanResponse(
        String description,
        List<WorkoutDay> workoutDays
) {
    public record WorkoutDay(
            int dayOfWeek,
            String name,
            String notes,
            int displayOrder,
            List<Exercise> exercises
    ) {}

    public record Exercise(
            String name,
            int sets,
            String reps,
            @JsonProperty("weightKg") BigDecimal weightKg,
            Integer restSeconds,
            String notes,
            int displayOrder
    ) {}
}