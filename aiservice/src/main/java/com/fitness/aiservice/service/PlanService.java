package com.fitness.aiservice.service;

import com.fitness.aiservice.dto.FitnessPlanResponse;
import com.fitness.aiservice.dto.PageResponse;
import com.fitness.aiservice.model.FitnessPlan;
import com.fitness.aiservice.model.PlanStatus;
import com.fitness.aiservice.repository.FitnessPlanRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class PlanService {
    private final FitnessPlanRepository planRepository;

    public PlanService(FitnessPlanRepository planRepository) {
        this.planRepository = planRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<FitnessPlanResponse> getUserPlans(UUID userId, Pageable pageable) {
        Page<FitnessPlan> page = planRepository.findWithDetailsByUserId(userId, pageable);
        return PageResponse.from(page.map(FitnessPlanResponse::from));
    }

    @Transactional(readOnly = true)
    public FitnessPlanResponse getPlan(UUID planId) {
        FitnessPlan plan = planRepository.findWithDetailsById(planId)
                .orElseThrow(() -> new PlanNotFoundException("Plan not found: " + planId));
        return FitnessPlanResponse.from(plan);
    }

    @Transactional
    public FitnessPlanResponse updatePlanStatus(UUID planId, PlanStatus status) {
        FitnessPlan plan = planRepository.findById(planId)
                .orElseThrow(() -> new PlanNotFoundException("Plan not found: " + planId));
        plan.setStatus(status);
        plan.incrementVersion();
        return FitnessPlanResponse.from(planRepository.save(plan));
    }

    @Transactional
    public void deletePlan(UUID planId) {
        if (!planRepository.existsById(planId)) {
            throw new PlanNotFoundException("Plan not found: " + planId);
        }
        planRepository.deleteById(planId);
    }

    @Transactional(readOnly = true)
    public PageResponse<FitnessPlanResponse> getUserPlansByStatus(UUID userId, PlanStatus status, Pageable pageable) {
        Page<FitnessPlan> page = planRepository.findWithDetailsByUserIdAndStatus(userId, status, pageable);
        return PageResponse.from(page.map(FitnessPlanResponse::from));
    }

    @Transactional(readOnly = true)
    public FitnessPlanResponse getPlanForUser(UUID planId, UUID userId) {
        FitnessPlan plan = planRepository.findWithDetailsById(planId)
                .orElseThrow(() -> new PlanNotFoundException("Plan not found: " + planId));
        if (!plan.getUserId().equals(userId)) {
            throw new PlanNotFoundException("Plan not found: " + planId);
        }
        return FitnessPlanResponse.from(plan);
    }

    @Transactional
    public FitnessPlanResponse updatePlanStatusForUser(UUID planId, UUID userId, PlanStatus status) {
        FitnessPlan plan = planRepository.findById(planId)
                .orElseThrow(() -> new PlanNotFoundException("Plan not found: " + planId));
        if (!plan.getUserId().equals(userId)) {
            throw new PlanNotFoundException("Plan not found: " + planId);
        }
        plan.setStatus(status);
        plan.incrementVersion();
        return FitnessPlanResponse.from(planRepository.save(plan));
    }

    @Transactional
    public void deletePlanForUser(UUID planId, UUID userId) {
        FitnessPlan plan = planRepository.findById(planId)
                .orElseThrow(() -> new PlanNotFoundException("Plan not found: " + planId));
        if (!plan.getUserId().equals(userId)) {
            throw new PlanNotFoundException("Plan not found: " + planId);
        }
        planRepository.delete(plan);
    }

    public static class PlanNotFoundException extends RuntimeException {
        public PlanNotFoundException(String message) { super(message); }
    }
}