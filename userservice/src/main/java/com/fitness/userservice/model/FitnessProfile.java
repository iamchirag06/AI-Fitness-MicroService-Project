package com.fitness.userservice.model;

import jakarta.persistence.*;

import java.util.UUID;

@Entity
@Table(name = "fitness_profiles")
public class FitnessProfile {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(length = 1000)
    private String goals;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private ExperienceLevel experienceLevel;

    @Column(length = 1000)
    private String availableEquipment;

    @Column(length = 1000)
    private String preferences;

    protected FitnessProfile() { }

    public FitnessProfile(String goals, ExperienceLevel experienceLevel, String availableEquipment, String preferences) {
        this.goals = goals;
        this.experienceLevel = experienceLevel;
        this.availableEquipment = availableEquipment;
        this.preferences = preferences;
    }

    void setUser(User user) { this.user = user; }
    public UUID getId() { return id; }
    public String getGoals() { return goals; }
    public ExperienceLevel getExperienceLevel() { return experienceLevel; }
    public String getAvailableEquipment() { return availableEquipment; }
    public String getPreferences() { return preferences; }

    public void update(String goals, ExperienceLevel experienceLevel, String availableEquipment, String preferences) {
        this.goals = goals;
        this.experienceLevel = experienceLevel;
        this.availableEquipment = availableEquipment;
        this.preferences = preferences;
    }
}
