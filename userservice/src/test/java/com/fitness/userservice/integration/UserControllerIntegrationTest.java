package com.fitness.userservice.integration;

import com.fitness.userservice.dto.LoginRequest;
import com.fitness.userservice.dto.LoginResponse;
import com.fitness.userservice.dto.RegisterRequest;
import com.fitness.userservice.dto.UserResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class UserControllerIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17-alpine")
            .withDatabaseName("fitness")
            .withUsername("fitness")
            .withPassword("fitness-local");

    @DynamicPropertySource
    static void overrideProps(DynamicPropertyRegistry registry) {
        registry.add("app.jwt.secret", () -> "test-secret-key-min-32-chars-long-for-hmac-sha256");
    }

    @Autowired
    TestRestTemplate restTemplate;

    @Test
    void registerAndLoginFlow() {
        // Register
        RegisterRequest registerRequest = new RegisterRequest(
                "test@example.com", "password123", "Test", "User",
                "Build strength", com.fitness.userservice.model.ExperienceLevel.BEGINNER,
                "Dumbbells", "3x/week"
        );
        ResponseEntity<UserResponse> registerResponse = restTemplate.postForEntity("/api/v1/users", registerRequest, UserResponse.class);

        assertThat(registerResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(registerResponse.getBody()).isNotNull();
        assertThat(registerResponse.getBody().email()).isEqualTo("test@example.com");
        assertThat(registerResponse.getBody().firstName()).isEqualTo("Test");
        assertThat(registerResponse.getBody().fitnessProfile()).isNotNull();
        assertThat(registerResponse.getBody().fitnessProfile().goals()).isEqualTo("Build strength");

        UUID userId = registerResponse.getBody().id();

        // Login
        LoginRequest loginRequest = new LoginRequest("test@example.com", "password123");
        ResponseEntity<LoginResponse> loginResponse = restTemplate.postForEntity("/api/v1/auth/login", loginRequest, LoginResponse.class);

        assertThat(loginResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(loginResponse.getBody()).isNotNull();
        assertThat(loginResponse.getBody().accessToken()).isNotBlank();
        assertThat(loginResponse.getBody().refreshToken()).isNotBlank();
        assertThat(loginResponse.getBody().userId()).isEqualTo(userId);

        String accessToken = loginResponse.getBody().accessToken();

        // Get user with auth
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);
        HttpEntity<Void> entity = new HttpEntity<>(headers);

        ResponseEntity<UserResponse> getResponse = restTemplate.exchange("/api/v1/users/" + userId, HttpMethod.GET, entity, UserResponse.class);

        assertThat(getResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(getResponse.getBody()).isNotNull();
        assertThat(getResponse.getBody().id()).isEqualTo(userId);

        // Update profile with auth
        com.fitness.userservice.dto.FitnessProfileRequest profileRequest = new com.fitness.userservice.dto.FitnessProfileRequest(
                "New goals", com.fitness.userservice.model.ExperienceLevel.INTERMEDIATE,
                "Barbell", "4x/week"
        );
        HttpEntity<com.fitness.userservice.dto.FitnessProfileRequest> profileEntity = new HttpEntity<>(profileRequest, headers);

        ResponseEntity<UserResponse> updateResponse = restTemplate.exchange(
                "/api/v1/users/" + userId + "/fitness-profile", HttpMethod.PUT, profileEntity, UserResponse.class);

        assertThat(updateResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(updateResponse.getBody().fitnessProfile().goals()).isEqualTo("New goals");
        assertThat(updateResponse.getBody().fitnessProfile().experienceLevel()).isEqualTo(com.fitness.userservice.model.ExperienceLevel.INTERMEDIATE);
    }

    @Test
    void duplicateEmailReturnsConflict() {
        RegisterRequest request = new RegisterRequest(
                "dup@example.com", "password123", "Test", "User", null, null, null, null
        );
        restTemplate.postForEntity("/api/v1/users", request, UserResponse.class);
        ResponseEntity<String> second = restTemplate.postForEntity("/api/v1/users", request, String.class);

        assertThat(second.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(second.getBody()).contains("already exists");
    }

    @Test
    void invalidCredentialsReturnsUnauthorized() {
        LoginRequest request = new LoginRequest("nonexistent@example.com", "wrongpassword");
        ResponseEntity<String> response = restTemplate.postForEntity("/api/v1/auth/login", request, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody()).contains("Invalid email or password");
    }

    @Test
    void refreshTokenWorks() {
        // Register and login
        RegisterRequest registerRequest = new RegisterRequest(
                "refresh@example.com", "password123", "Test", "User", null, null, null, null
        );
        UUID userId = restTemplate.postForEntity("/api/v1/users", registerRequest, UserResponse.class).getBody().id();

        LoginRequest loginRequest = new LoginRequest("refresh@example.com", "password123");
        ResponseEntity<LoginResponse> loginResponse = restTemplate.postForEntity("/api/v1/auth/login", loginRequest, LoginResponse.class);
        String refreshToken = loginResponse.getBody().refreshToken();

        // Refresh
        com.fitness.userservice.dto.RefreshRequest refreshRequest = new com.fitness.userservice.dto.RefreshRequest(refreshToken);
        ResponseEntity<LoginResponse> refreshResponse = restTemplate.postForEntity("/api/v1/auth/refresh", refreshRequest, LoginResponse.class);

        assertThat(refreshResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(refreshResponse.getBody().accessToken()).isNotEqualTo(loginResponse.getBody().accessToken());
        assertThat(refreshResponse.getBody().refreshToken()).isNotEqualTo(refreshToken);
        assertThat(refreshResponse.getBody().userId()).isEqualTo(userId);
    }

    @Test
    void invalidRefreshTokenReturnsUnauthorized() {
        com.fitness.userservice.dto.RefreshRequest request = new com.fitness.userservice.dto.RefreshRequest("invalid-token");
        ResponseEntity<String> response = restTemplate.postForEntity("/api/v1/auth/refresh", request, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody()).contains("Invalid or expired refresh token");
    }

    @Test
    void validationErrorReturnsBadRequest() {
        RegisterRequest request = new RegisterRequest(
                "invalid-email", "short", "", "User", null, null, null, null
        );
        ResponseEntity<String> response = restTemplate.postForEntity("/api/v1/users", request, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).contains("Validation failed");
    }

    @Test
    void unauthenticatedAccessReturnsUnauthorized() {
        UUID randomId = UUID.randomUUID();
        ResponseEntity<String> response = restTemplate.getForEntity("/api/v1/users/" + randomId, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
}