package com.fitness.aiservice.dto;

import com.fitness.aiservice.model.PlanStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record FitnessPlanResponse(
        UUID id,
        UUID userId,
        String name,
        String description,
        PlanStatus status,
        int version,
        List<WorkoutDayResponse> workoutDays,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static FitnessPlanResponse from(com.fitness.aiservice.model.FitnessPlan plan) {
        List<WorkoutDayResponse> dayResponses = plan.getWorkoutDays().stream()
                .map(WorkoutDayResponse::from)
                .toList();
        return new FitnessPlanResponse(
                plan.getId(), plan.getUserId(), plan.getName(), plan.getDescription(),
                plan.getStatus(), plan.getVersion(), dayResponses,
                plan.getCreatedAt(), plan.getUpdatedAt()
        );
    }

    public record WorkoutDayResponse(
            UUID id,
            int dayOfWeek,
            String name,
            String notes,
            int displayOrder,
            List<ExerciseResponse> exercises
    ) {
        public static WorkoutDayResponse from(com.fitness.aiservice.model.WorkoutDay day) {
            List<ExerciseResponse> exerciseResponses = day.getExercises().stream()
                    .map(ExerciseResponse::from)
                    .toList();
            return new WorkoutDayResponse(day.getId(), day.getDayOfWeek(), day.getName(),
                    day.getNotes(), day.getDisplayOrder(), exerciseResponses);
        }
    }

    public record ExerciseResponse(
            UUID id,
            String name,
            int sets,
            String reps,
            java.math.BigDecimal weightKg,
            Integer restSeconds,
            String notes,
            int displayOrder
    ) {
        public static ExerciseResponse from(com.fitness.aiservice.model.Exercise exercise) {
            return new ExerciseResponse(exercise.getId(), exercise.getName(), exercise.getSets(),
                    exercise.getReps(), exercise.getWeightKg(), exercise.getRestSeconds(),
                    exercise.getNotes(), exercise.getDisplayOrder());
        }
    }
}