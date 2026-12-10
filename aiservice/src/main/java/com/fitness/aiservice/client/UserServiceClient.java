package com.fitness.aiservice.client;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.UUID;

@Component
public class UserServiceClient {
    private final RestClient restClient;

    public UserServiceClient(RestClient.Builder builder, @org.springframework.beans.factory.annotation.Value("${app.userservice.url}") String baseUrl) {
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    @CircuitBreaker(name = "userservice", fallbackMethod = "getFitnessProfileFallback")
    @Retry(name = "userservice")
    public FitnessProfileResponse getFitnessProfile(UUID userId, String accessToken) {
        try {
            UserResponse response = restClient.get()
                    .uri("/api/v1/users/{id}", userId)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                    .retrieve()
                    .onStatus(HttpStatusCode::is4xxClientError, (request, response) -> {
                        if (response.getStatusCode().value() == 404) {
                            throw new UserNotFoundException("User not found: " + userId);
                        }
                        if (response.getStatusCode().value() == 401) {
                            throw new UnauthorizedException("Invalid or expired token");
                        }
                        throw new RuntimeException("Client error: " + response.getStatusCode());
                    })
                    .onStatus(HttpStatusCode::is5xxServerError, (request, response) -> {
                        throw new RuntimeException("Server error: " + response.getStatusCode());
                    })
                    .body(UserResponse.class);

            if (response.fitnessProfile() == null) {
                throw new FitnessProfileNotFoundException("No fitness profile found for user: " + userId);
            }
            return response.fitnessProfile();

        } catch (UserNotFoundException | FitnessProfileNotFoundException | UnauthorizedException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("Failed to fetch fitness profile: " + e.getMessage(), e);
        }
    }

    // Fallback method for circuit breaker
    private FitnessProfileResponse getFitnessProfileFallback(UUID userId, String accessToken, Exception ex) {
        throw new UserServiceUnavailableException("User service is temporarily unavailable. Please try again later.", ex);
    }

    public record UserResponse(
            UUID id,
            String email,
            String firstName,
            String lastName,
            com.fitness.aiservice.model.UserRole role,
            FitnessProfileResponse fitnessProfile,
            java.time.LocalDateTime createdAt
    ) { }

    public record FitnessProfileResponse(
            String goals,
            com.fitness.aiservice.model.ExperienceLevel experienceLevel,
            String availableEquipment,
            String preferences
    ) { }

    public static class UserNotFoundException extends RuntimeException {
        public UserNotFoundException(String message) { super(message); }
    }

    public static class FitnessProfileNotFoundException extends RuntimeException {
        public FitnessProfileNotFoundException(String message) { super(message); }
    }

    public static class UnauthorizedException extends RuntimeException {
        public UnauthorizedException(String message) { super(message); }
    }

    public static class UserServiceUnavailableException extends RuntimeException {
        public UserServiceUnavailableException(String message, Throwable cause) { super(message, cause); }
    }
}