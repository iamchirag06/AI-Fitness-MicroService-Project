package com.fitness.userservice.dto;

import com.fitness.userservice.model.ExperienceLevel;
import com.fitness.userservice.model.User;
import com.fitness.userservice.model.UserRole;

import java.time.LocalDateTime;
import java.util.UUID;

public record UserResponse(
        UUID id,
        String email,
        String firstName,
        String lastName,
        UserRole role,
        FitnessProfileResponse fitnessProfile,
        LocalDateTime createdAt
) {
    public static UserResponse from(User user) {
        var profile = user.getFitnessProfile();
        FitnessProfileResponse profileResponse = profile == null ? null : new FitnessProfileResponse(
                profile.getGoals(), profile.getExperienceLevel(), profile.getAvailableEquipment(), profile.getPreferences());
        return new UserResponse(user.getId(), user.getEmail(), user.getFirstName(), user.getLastName(),
                user.getRole(), profileResponse, user.getCreatedAt());
    }

    public record FitnessProfileResponse(String goals, ExperienceLevel experienceLevel,
                                         String availableEquipment, String preferences) { }
}
