package com.fitness.aiservice.integration;

import com.fitness.aiservice.dto.FitnessPlanResponse;
import com.fitness.aiservice.dto.GeneratePlanRequest;
import com.fitness.aiservice.model.PlanStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.*;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class PlanControllerIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17-alpine")
            .withDatabaseName("fitness")
            .withUsername("fitness")
            .withPassword("fitness-local");

    @DynamicPropertySource
    static void overrideProps(DynamicPropertyRegistry registry) {
        registry.add("app.jwt.secret", () -> "test-secret-key-min-32-chars-long-for-hmac-sha256");
        registry.add("spring.ai.openai.api-key", () -> "test-key");
        registry.add("app.userservice.url", () -> "http://localhost:8081");
    }

    @Autowired
    TestRestTemplate restTemplate;

    @Test
    void generatePlan_requiresAuth() {
        GeneratePlanRequest request = new GeneratePlanRequest("Test Plan", "Focus on strength");
        ResponseEntity<String> response = restTemplate.postForEntity("/api/v1/plans/generate", request, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void getPlans_requiresAuth() {
        ResponseEntity<String> response = restTemplate.getForEntity("/api/v1/plans", String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void healthEndpoint_accessible() {
        ResponseEntity<String> response = restTemplate.getForEntity("/actuator/health", String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }
}