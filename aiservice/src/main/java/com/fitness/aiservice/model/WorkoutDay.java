package com.fitness.aiservice.model;

import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "workout_days")
public class WorkoutDay {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plan_id", nullable = false)
    private FitnessPlan plan;

    @Column(name = "day_of_week", nullable = false)
    private int dayOfWeek;

    @Column(length = 100)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(name = "display_order", nullable = false)
    private int displayOrder = 0;

    @OneToMany(mappedBy = "workoutDay", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("displayOrder ASC")
    private List<Exercise> exercises = new ArrayList<>();

    protected WorkoutDay() { }

    public WorkoutDay(int dayOfWeek, String name, String notes, int displayOrder) {
        this.dayOfWeek = dayOfWeek;
        this.name = name;
        this.notes = notes;
        this.displayOrder = displayOrder;
    }

    public UUID getId() { return id; }
    public FitnessPlan getPlan() { return plan; }
    public int getDayOfWeek() { return dayOfWeek; }
    public String getName() { return name; }
    public String getNotes() { return notes; }
    public int getDisplayOrder() { return displayOrder; }
    public List<Exercise> getExercises() { return exercises; }

    void setPlan(FitnessPlan plan) { this.plan = plan; }
    public void setDayOfWeek(int dayOfWeek) { this.dayOfWeek = dayOfWeek; }
    public void setName(String name) { this.name = name; }
    public void setNotes(String notes) { this.notes = notes; }
    public void setDisplayOrder(int displayOrder) { this.displayOrder = displayOrder; }

    public void addExercise(Exercise exercise) {
        exercises.add(exercise);
        exercise.setWorkoutDay(this);
    }

    public void removeExercise(Exercise exercise) {
        exercises.remove(exercise);
        exercise.setWorkoutDay(null);
    }
}