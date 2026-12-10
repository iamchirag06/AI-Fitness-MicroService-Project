package com.fitness.aiservice.service;

import com.fitness.aiservice.client.UserServiceClient;
import com.fitness.aiservice.dto.FitnessPlanResponse;
import com.fitness.aiservice.dto.GeneratePlanRequest;
import com.fitness.aiservice.dto.llm.LlmPlanResponse;
import com.fitness.aiservice.model.Exercise;
import com.fitness.aiservice.model.FitnessPlan;
import com.fitness.aiservice.model.PlanStatus;
import com.fitness.aiservice.model.WorkoutDay;
import com.fitness.aiservice.repository.FitnessPlanRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class PlanGenerationService {
    private static final Logger log = LoggerFactory.getLogger(PlanGenerationService.class);

    private final ChatModel chatModel;
    private final FitnessPlanRepository planRepository;
    private final UserServiceClient userServiceClient;
    private final ObjectMapper objectMapper;

    public PlanGenerationService(ChatModel chatModel,
                                 FitnessPlanRepository planRepository,
                                 UserServiceClient userServiceClient,
                                 ObjectMapper objectMapper) {
        this.chatModel = chatModel;
        this.planRepository = planRepository;
        this.userServiceClient = userServiceClient;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public FitnessPlanResponse generatePlan(UUID userId, String accessToken, GeneratePlanRequest request) {
        // Fetch user's fitness profile from userservice
        UserServiceClient.FitnessProfileResponse profile = userServiceClient.getFitnessProfile(userId, accessToken);

        // Use override if provided
        String experienceLevel = request.experienceLevelOverride() != null 
                ? request.experienceLevelOverride() 
                : (profile.experienceLevel() != null ? profile.experienceLevel() : "BEGINNER");

        // Build prompt for LLM
        String prompt = buildPrompt(profile, experienceLevel, request.additionalNotes());

        // Call LLM
        String llmResponse = chatModel.call(new Prompt(prompt)).getResult().getOutput().getText();

        log.debug("LLM Response: {}", llmResponse);

        // Parse LLM response into structured plan
        FitnessPlan plan = parsePlanResponse(llmResponse, userId, request.planName());

        // Save to database
        FitnessPlan savedPlan = planRepository.save(plan);

        return FitnessPlanResponse.from(savedPlan);
    }

    private String buildPrompt(UserServiceClient.FitnessProfileResponse profile, String experienceLevel, String additionalNotes) {
        return """
                You are an expert fitness coach creating a personalized weekly workout plan.
                
                User Profile:
                - Goals: %s
                - Experience Level: %s
                - Available Equipment: %s
                - Preferences: %s
                %s
                
                Create a 7-day workout plan (Monday=0 through Sunday=6) in JSON format.
                Each day should have 3-6 exercises appropriate for the user's level and equipment.
                
                Respond ONLY with valid JSON in this exact format:
                {
                  "description": "Brief overview of the plan",
                  "workoutDays": [
                    {
                      "dayOfWeek": 0,
                      "name": "Monday - Upper Body Strength",
                      "notes": "Focus on compound movements",
                      "displayOrder": 0,
                      "exercises": [
                        {
                          "name": "Push-ups",
                          "sets": 3,
                          "reps": "10-12",
                          "weightKg": null,
                          "restSeconds": 60,
                          "notes": "Keep core tight",
                          "displayOrder": 0
                        }
                      ]
                    }
                  ]
                }
                
                Rules:
                - dayOfWeek: 0=Monday, 6=Sunday
                - Include at least 1 rest day (no exercises or empty array)
                - Reps can be ranges like "8-12" or "10-15"
                - weightKg: number or null for bodyweight exercises
                - restSeconds: typically 60-120 for strength, 30-60 for hypertrophy
                - Match equipment to what user has available
                - Progress logically through the week
                """.formatted(
                profile.goals() != null ? profile.goals() : "General fitness",
                experienceLevel,
                profile.availableEquipment() != null ? profile.availableEquipment() : "Bodyweight only",
                profile.preferences() != null ? profile.preferences() : "3-4 sessions per week",
                additionalNotes != null && !additionalNotes.isBlank() ? "Additional Notes: " + additionalNotes : ""
        );
    }

    private FitnessPlan parsePlanResponse(String json, UUID userId, String planName) {
        // Extract JSON from response (in case LLM adds markdown)
        String cleanJson = extractJson(json);

        // Parse using Jackson
        LlmPlanResponse llmResponse;
        try {
            llmResponse = objectMapper.readValue(cleanJson, LlmPlanResponse.class);
        } catch (JsonProcessingException e) {
            log.error("Failed to parse LLM response as JSON: {}", cleanJson, e);
            throw new PlanParsingException("Failed to parse AI response: " + e.getMessage(), e);
        }

        // Validate parsed response
        validateLlmResponse(llmResponse);

        // Convert to domain entities
        FitnessPlan plan = new FitnessPlan(userId, planName, llmResponse.description());

        for (LlmPlanResponse.WorkoutDay dayDto : llmResponse.workoutDays()) {
            WorkoutDay day = new WorkoutDay(
                    dayDto.dayOfWeek(),
                    dayDto.name(),
                    dayDto.notes(),
                    dayDto.displayOrder()
            );

            if (dayDto.exercises() != null) {
                for (LlmPlanResponse.Exercise exDto : dayDto.exercises()) {
                    Exercise exercise = new Exercise(
                            exDto.name(),
                            exDto.sets(),
                            exDto.reps(),
                            exDto.weightKg() != null ? new BigDecimal(exDto.weightKg().toString()) : null,
                            exDto.restSeconds(),
                            exDto.notes(),
                            exDto.displayOrder()
                    );
                    day.addExercise(exercise);
                }
            }
            plan.addWorkoutDay(day);
        }

        return plan;
    }

    private void validateLlmResponse(LlmPlanResponse response) {
        if (response.description() == null || response.description().isBlank()) {
            throw new PlanParsingException("Plan description is required");
        }
        if (response.workoutDays() == null || response.workoutDays().isEmpty()) {
            throw new PlanParsingException("At least one workout day is required");
        }
        if (response.workoutDays().size() > 7) {
            throw new PlanParsingException("Cannot have more than 7 workout days");
        }

        boolean hasRestDay = false;
        for (LlmPlanResponse.WorkoutDay day : response.workoutDays()) {
            if (day.dayOfWeek() < 0 || day.dayOfWeek() > 6) {
                throw new PlanParsingException("dayOfWeek must be between 0 (Monday) and 6 (Sunday)");
            }
            if (day.exercises() == null || day.exercises().isEmpty()) {
                hasRestDay = true;
            } else {
                for (LlmPlanResponse.Exercise ex : day.exercises()) {
                    if (ex.name() == null || ex.name().isBlank()) {
                        throw new PlanParsingException("Exercise name is required");
                    }
                    if (ex.sets() <= 0) {
                        throw new PlanParsingException("Sets must be positive");
                    }
                    if (ex.reps() == null || ex.reps().isBlank()) {
                        throw new PlanParsingException("Reps are required");
                    }
                    if (ex.weightKg() != null && exDto.weightKg().compareTo(BigDecimal.ZERO) < 0) {
                        throw new PlanParsingException("Weight cannot be negative");
                    }
                    if (ex.restSeconds() != null && ex.restSeconds() < 0) {
                        throw new PlanParsingException("Rest seconds cannot be negative");
                    }
                }
            }
        }

        if (!hasRestDay) {
            log.warn("Generated plan has no rest day (all days have exercises)");
        }
    }

    private String extractJson(String response) {
        // Try to find JSON between ```json and ``` or { and }
        Pattern pattern = Pattern.compile("```json\\s*(\\{.*?\\})\\s*```", Pattern.DOTALL);
        Matcher matcher = pattern.matcher(response);
        if (matcher.find()) {
            return matcher.group(1);
        }
        // Fallback: find first { to last }
        int first = response.indexOf('{');
        int last = response.lastIndexOf('}');
        if (first >= 0 && last > first) {
            return response.substring(first, last + 1);
        }
        return response;
    }

    public static class PlanParsingException extends RuntimeException {
        public PlanParsingException(String message) { super(message); }
        public PlanParsingException(String message, Throwable cause) { super(message, cause); }
    }
}