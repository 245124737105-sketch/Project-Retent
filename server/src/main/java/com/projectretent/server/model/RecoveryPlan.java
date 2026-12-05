package com.projectretent.server.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "recovery_plans")
public class RecoveryPlan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id")
    private Project project;

    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    private PlanStatus status = PlanStatus.ACTIVE;

    private Integer totalExercises = 0;
    private Integer completedExercises = 0;

    private LocalDateTime createdAt = LocalDateTime.now();
    private LocalDateTime completedAt;

    @OneToMany(mappedBy = "recoveryPlan", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<RecoveryExercise> exercises = new ArrayList<>();

    public enum PlanStatus {
        ACTIVE,
        COMPLETED
    }

    public RecoveryPlan() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public Project getProject() { return project; }
    public void setProject(Project project) { this.project = project; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public PlanStatus getStatus() { return status; }
    public void setStatus(PlanStatus status) { this.status = status; }

    public Integer getTotalExercises() { return totalExercises; }
    public void setTotalExercises(Integer totalExercises) { this.totalExercises = totalExercises; }

    public Integer getCompletedExercises() { return completedExercises; }
    public void setCompletedExercises(Integer completedExercises) { this.completedExercises = completedExercises; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }

    public List<RecoveryExercise> getExercises() { return exercises; }
    public void setExercises(List<RecoveryExercise> exercises) { this.exercises = exercises; }

    public void addExercise(RecoveryExercise exercise) {
        exercises.add(exercise);
        exercise.setRecoveryPlan(this);
    }
}
