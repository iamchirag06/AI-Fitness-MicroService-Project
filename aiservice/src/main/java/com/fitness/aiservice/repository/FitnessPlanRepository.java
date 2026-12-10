package com.fitness.aiservice.repository;

import com.fitness.aiservice.model.FitnessPlan;
import com.fitness.aiservice.model.PlanStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface FitnessPlanRepository extends JpaRepository<FitnessPlan, UUID> {
    Page<FitnessPlan> findByUserIdOrderByCreatedAtDesc(UUID userId, Pageable pageable);

    Page<FitnessPlan> findByUserIdAndStatusOrderByCreatedAtDesc(UUID userId, PlanStatus status, Pageable pageable);

    @Query("SELECT fp FROM FitnessPlan fp JOIN FETCH fp.workoutDays wd JOIN FETCH wd.exercises WHERE fp.id = :id")
    Optional<FitnessPlan> findWithDetailsById(@Param("id") UUID id);

    @Query("SELECT fp FROM FitnessPlan fp JOIN FETCH fp.workoutDays wd JOIN FETCH wd.exercises WHERE fp.userId = :userId ORDER BY fp.createdAt DESC")
    Page<FitnessPlan> findWithDetailsByUserId(@Param("userId") UUID userId, Pageable pageable);

    @Query("SELECT fp FROM FitnessPlan fp JOIN FETCH fp.workoutDays wd JOIN FETCH wd.exercises WHERE fp.userId = :userId AND fp.status = :status ORDER BY fp.createdAt DESC")
    Page<FitnessPlan> findWithDetailsByUserIdAndStatus(@Param("userId") UUID userId, @Param("status") PlanStatus status, Pageable pageable);
}