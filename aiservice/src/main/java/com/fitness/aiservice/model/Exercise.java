package com.fitness.aiservice.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "exercises")
public class Exercise {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "workout_day_id", nullable = false)
    private WorkoutDay workoutDay;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false)
    private int sets;

    @Column(nullable = false, length = 50)
    private String reps;

    @Column(name = "weight_kg", precision = 6, scale = 2)
    private BigDecimal weightKg;

    @Column(name = "rest_seconds")
    private Integer restSeconds;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(name = "display_order", nullable = false)
    private int displayOrder = 0;

    protected Exercise() { }

    public Exercise(String name, int sets, String reps, BigDecimal weightKg, Integer restSeconds, String notes, int displayOrder) {
        this.name = name;
        this.sets = sets;
        this.reps = reps;
        this.weightKg = weightKg;
        this.restSeconds = restSeconds;
        this.notes = notes;
        this.displayOrder = displayOrder;
    }

    public UUID getId() { return id; }
    public WorkoutDay getWorkoutDay() { return workoutDay; }
    public String getName() { return name; }
    public int getSets() { return sets; }
    public String getReps() { return reps; }
    public BigDecimal getWeightKg() { return weightKg; }
    public Integer getRestSeconds() { return restSeconds; }
    public String getNotes() { return notes; }
    public int getDisplayOrder() { return displayOrder; }

    void setWorkoutDay(WorkoutDay workoutDay) { this.workoutDay = workoutDay; }
    public void setName(String name) { this.name = name; }
    public void setSets(int sets) { this.sets = sets; }
    public void setReps(String reps) { this.reps = reps; }
    public void setWeightKg(BigDecimal weightKg) { this.weightKg = weightKg; }
    public void setRestSeconds(Integer restSeconds) { this.restSeconds = restSeconds; }
    public void setNotes(String notes) { this.notes = notes; }
    public void setDisplayOrder(int displayOrder) { this.displayOrder = displayOrder; }
}