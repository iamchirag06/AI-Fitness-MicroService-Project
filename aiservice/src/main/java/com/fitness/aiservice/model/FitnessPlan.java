package com.fitness.aiservice.model;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "fitness_plans")
public class FitnessPlan {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PlanStatus status = PlanStatus.DRAFT;

    @Column(nullable = false)
    private int version = 1;

    @OneToMany(mappedBy = "plan", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("dayOfWeek ASC, displayOrder ASC")
    private List<WorkoutDay> workoutDays = new ArrayList<>();

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected FitnessPlan() { }

    public FitnessPlan(UUID userId, String name, String description) {
        this.userId = userId;
        this.name = name;
        this.description = description;
    }

    public UUID getId() { return id; }
    public UUID getUserId() { return userId; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public PlanStatus getStatus() { return status; }
    public int getVersion() { return version; }
    public List<WorkoutDay> getWorkoutDays() { return workoutDays; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }

    public void setName(String name) { this.name = name; }
    public void setDescription(String description) { this.description = description; }
    public void setStatus(PlanStatus status) { this.status = status; }
    public void incrementVersion() { this.version++; }

    public void addWorkoutDay(WorkoutDay day) {
        workoutDays.add(day);
        day.setPlan(this);
    }

    public void removeWorkoutDay(WorkoutDay day) {
        workoutDays.remove(day);
        day.setPlan(null);
    }
}