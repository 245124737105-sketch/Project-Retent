package com.projectretent.server.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "assessment_results")
public class AssessmentResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assessment_id")
    @JsonIgnore
    private Assessment assessment;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id")
    private Project project;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "skill_id")
    private Skill skill;

    @Column(nullable = false)
    private Double score = 0.0; // 0.0 to 100.0%

    private Boolean gapDetected = false;

    @Column(columnDefinition = "TEXT")
    private String feedback;

    private LocalDateTime testedAt = LocalDateTime.now();

    public AssessmentResult() {}

    public AssessmentResult(Assessment assessment, User user, Project project, Skill skill, Double score, Boolean gapDetected, String feedback) {
        this.assessment = assessment;
        this.user = user;
        this.project = project;
        this.skill = skill;
        this.score = score;
        this.gapDetected = gapDetected;
        this.feedback = feedback;
        this.testedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Assessment getAssessment() { return assessment; }
    public void setAssessment(Assessment assessment) { this.assessment = assessment; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public Project getProject() { return project; }
    public void setProject(Project project) { this.project = project; }

    public Skill getSkill() { return skill; }
    public void setSkill(Skill skill) { this.skill = skill; }

    public Double getScore() { return score; }
    public void setScore(Double score) { this.score = score; }

    public Boolean getGapDetected() { return gapDetected; }
    public void setGapDetected(Boolean gapDetected) { this.gapDetected = gapDetected; }

    public String getFeedback() { return feedback; }
    public void setFeedback(String feedback) { this.feedback = feedback; }

    public LocalDateTime getTestedAt() { return testedAt; }
    public void setTestedAt(LocalDateTime testedAt) { this.testedAt = testedAt; }
}
