package com.projectretent.server.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "skill_gaps")
public class SkillGap {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id")
    private Project project;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "skill_id")
    private Skill skill;

    @Enumerated(EnumType.STRING)
    private GapSeverity gapSeverity = GapSeverity.MEDIUM; // HIGH, MEDIUM, LOW

    private Double retentionScore = 0.0; // 0.0 to 100.0%

    private Integer priorityScore = 50; // 1 to 100 prioritization weight

    @Column(columnDefinition = "TEXT")
    private String diagnosisNotes;

    private Boolean verifiedRecovered = false;

    private LocalDateTime createdAt = LocalDateTime.now();
    private LocalDateTime updatedAt = LocalDateTime.now();

    public enum GapSeverity {
        HIGH,
        MEDIUM,
        LOW
    }

    public SkillGap() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public Project getProject() { return project; }
    public void setProject(Project project) { this.project = project; }

    public Skill getSkill() { return skill; }
    public void setSkill(Skill skill) { this.skill = skill; }

    public GapSeverity getGapSeverity() { return gapSeverity; }
    public void setGapSeverity(GapSeverity gapSeverity) { this.gapSeverity = gapSeverity; }

    public Double getRetentionScore() { return retentionScore; }
    public void setRetentionScore(Double retentionScore) { this.retentionScore = retentionScore; }

    public Integer getPriorityScore() { return priorityScore; }
    public void setPriorityScore(Integer priorityScore) { this.priorityScore = priorityScore; }

    public String getDiagnosisNotes() { return diagnosisNotes; }
    public void setDiagnosisNotes(String diagnosisNotes) { this.diagnosisNotes = diagnosisNotes; }

    public Boolean getVerifiedRecovered() { return verifiedRecovered; }
    public void setVerifiedRecovered(Boolean verifiedRecovered) { this.verifiedRecovered = verifiedRecovered; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
