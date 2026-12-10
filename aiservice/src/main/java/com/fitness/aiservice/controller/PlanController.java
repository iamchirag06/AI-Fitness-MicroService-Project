package com.fitness.aiservice.controller;

import com.fitness.aiservice.dto.FitnessPlanResponse;
import com.fitness.aiservice.dto.GeneratePlanRequest;
import com.fitness.aiservice.dto.PageResponse;
import com.fitness.aiservice.model.PlanStatus;
import com.fitness.aiservice.service.PlanGenerationService;
import com.fitness.aiservice.service.PlanService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/plans")
@Tag(name = "Fitness Plans", description = "AI-generated fitness plan management")
@SecurityRequirement(name = "bearerAuth")
public class PlanController {
    private final PlanGenerationService planGenerationService;
    private final PlanService planService;

    public PlanController(PlanGenerationService planGenerationService, PlanService planService) {
        this.planGenerationService = planGenerationService;
        this.planService = planService;
    }

    @PostMapping("/generate")
    @Operation(summary = "Generate a new fitness plan", description = "Creates a personalized weekly workout plan using AI based on user's fitness profile")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Plan generated successfully", content = @Content(schema = @Schema(implementation = FitnessPlanResponse.class))),
        @ApiResponse(responseCode = "401", description = "Unauthorized"),
        @ApiResponse(responseCode = "404", description = "User or fitness profile not found"),
        @ApiResponse(responseCode = "500", description = "AI generation failed")
    })
    public ResponseEntity<FitnessPlanResponse> generatePlan(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody GeneratePlanRequest request) {

        UUID userId = UUID.fromString(jwt.getSubject());
        String accessToken = jwt.getTokenValue();

        FitnessPlanResponse response = planGenerationService.generatePlan(userId, accessToken, request);
        return ResponseEntity.status(201).body(response);
    }

    @GetMapping
    @Operation(summary = "Get all user's fitness plans (paginated)", description = "Returns paginated fitness plans for the authenticated user")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Page of plans", content = @Content(schema = @Schema(implementation = PageResponse.class))),
        @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public PageResponse<FitnessPlanResponse> getUserPlans(
            @AuthenticationPrincipal Jwt jwt,
            @Parameter(description = "Page number (0-based)", example = "0") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size", example = "20") @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "Sort field", example = "createdAt") @RequestParam(defaultValue = "createdAt") String sortBy,
            @Parameter(description = "Sort direction", example = "DESC") @RequestParam(defaultValue = "DESC") String sortDir) {

        UUID userId = UUID.fromString(jwt.getSubject());
        Sort sort = Sort.by(Sort.Direction.fromString(sortDir), sortBy);
        Pageable pageable = PageRequest.of(page, size, sort);
        return planService.getUserPlans(userId, pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a specific fitness plan", description = "Returns detailed fitness plan with all workout days and exercises")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Plan found", content = @Content(schema = @Schema(implementation = FitnessPlanResponse.class))),
        @ApiResponse(responseCode = "401", description = "Unauthorized"),
        @ApiResponse(responseCode = "404", description = "Plan not found")
    })
    public FitnessPlanResponse getPlan(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return planService.getPlanForUser(id, userId);
    }

    @GetMapping("/status/{status}")
    @Operation(summary = "Get plans by status (paginated)", description = "Returns paginated plans filtered by status (DRAFT, ACTIVE, ARCHIVED)")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Page of plans", content = @Content(schema = @Schema(implementation = PageResponse.class))),
        @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public PageResponse<FitnessPlanResponse> getPlansByStatus(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable PlanStatus status,
            @Parameter(description = "Page number (0-based)", example = "0") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size", example = "20") @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "Sort field", example = "createdAt") @RequestParam(defaultValue = "createdAt") String sortBy,
            @Parameter(description = "Sort direction", example = "DESC") @RequestParam(defaultValue = "DESC") String sortDir) {

        UUID userId = UUID.fromString(jwt.getSubject());
        Sort sort = Sort.by(Sort.Direction.fromString(sortDir), sortBy);
        Pageable pageable = PageRequest.of(page, size, sort);
        return planService.getUserPlansByStatus(userId, status, pageable);
    }

    @PutMapping("/{id}/status")
    @Operation(summary = "Update plan status", description = "Updates the status of a fitness plan")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Status updated", content = @Content(schema = @Schema(implementation = FitnessPlanResponse.class))),
        @ApiResponse(responseCode = "401", description = "Unauthorized"),
        @ApiResponse(responseCode = "404", description = "Plan not found")
    })
    public FitnessPlanResponse updatePlanStatus(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @RequestParam PlanStatus status) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return planService.updatePlanStatusForUser(id, userId, status);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a fitness plan", description = "Permanently deletes a fitness plan")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Plan deleted"),
        @ApiResponse(responseCode = "401", description = "Unauthorized"),
        @ApiResponse(responseCode = "404", description = "Plan not found")
    })
    public ResponseEntity<Void> deletePlan(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        UUID userId = UUID.fromString(jwt.getSubject());
        planService.deletePlanForUser(id, userId);
        return ResponseEntity.noContent().build();
    }
}