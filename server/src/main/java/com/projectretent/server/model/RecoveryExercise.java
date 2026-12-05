package com.projectretent.server.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

@Entity
@Table(name = "recovery_exercises")
public class RecoveryExercise {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recovery_plan_id")
    @JsonIgnore
    private RecoveryPlan recoveryPlan;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "skill_id")
    private Skill skill;

    private String title;

    @Enumerated(EnumType.STRING)
    private ExerciseType exerciseType = ExerciseType.CODE_DRILL;

    @Column(columnDefinition = "TEXT")
    private String instructions;

    @Column(columnDefinition = "TEXT")
    private String starterCode;

    @Column(columnDefinition = "TEXT")
    private String solutionCode;

    @Column(columnDefinition = "TEXT")
    private String userSubmission;

    @Enumerated(EnumType.STRING)
    private ExerciseStatus status = ExerciseStatus.PENDING;

    @Column(columnDefinition = "TEXT")
    private String feedback;

    public enum ExerciseType {
        CONCEPT_REFRESHER,
        CODE_DRILL,
        PRACTICAL_FEATURE_FIX
    }

    public enum ExerciseStatus {
        PENDING,
        IN_PROGRESS,
        COMPLETED
    }

    public RecoveryExercise() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public RecoveryPlan getRecoveryPlan() { return recoveryPlan; }
    public void setRecoveryPlan(RecoveryPlan recoveryPlan) { this.recoveryPlan = recoveryPlan; }

    public Skill getSkill() { return skill; }
    public void setSkill(Skill skill) { this.skill = skill; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public ExerciseType getExerciseType() { return exerciseType; }
    public void setExerciseType(ExerciseType exerciseType) { this.exerciseType = exerciseType; }

    public String getInstructions() { return instructions; }
    public void setInstructions(String instructions) { this.instructions = instructions; }

    public String getStarterCode() { return starterCode; }
    public void setStarterCode(String starterCode) { this.starterCode = starterCode; }

    public String getSolutionCode() { return solutionCode; }
    public void setSolutionCode(String solutionCode) { this.solutionCode = solutionCode; }

    public String getUserSubmission() { return userSubmission; }
    public void setUserSubmission(String userSubmission) { this.userSubmission = userSubmission; }

    public ExerciseStatus getStatus() { return status; }
    public void setStatus(ExerciseStatus status) { this.status = status; }

    public String getFeedback() { return feedback; }
    public void setFeedback(String feedback) { this.feedback = feedback; }
}
