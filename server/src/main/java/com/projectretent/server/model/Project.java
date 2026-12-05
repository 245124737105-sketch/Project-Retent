package com.projectretent.server.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "projects")
public class Project {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(nullable = false)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    private String originalFilename;
    private String storagePath;
    private String repoUrl;

    private LocalDate completionDate; // When the student originally completed the project

    @Column(columnDefinition = "TEXT")
    private String detectedTechnologies; // Comma-separated or JSON list of detected tech (Spring, React, Express, MySQL...)

    private String architectureType; // e.g. "Microservices", "REST Monolith", "Client-Server"

    @Enumerated(EnumType.STRING)
    private ProjectStatus status = ProjectStatus.UPLOADED;

    private LocalDateTime createdAt = LocalDateTime.now();

    @OneToMany(mappedBy = "project", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ProjectModule> modules = new ArrayList<>();

    public enum ProjectStatus {
        UPLOADED,
        PARSED,
        DIAGNOSED,
        RECOVERING,
        VERIFIED
    }

    public Project() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getOriginalFilename() { return originalFilename; }
    public void setOriginalFilename(String originalFilename) { this.originalFilename = originalFilename; }

    public String getStoragePath() { return storagePath; }
    public void setStoragePath(String storagePath) { this.storagePath = storagePath; }

    public String getRepoUrl() { return repoUrl; }
    public void setRepoUrl(String repoUrl) { this.repoUrl = repoUrl; }

    public LocalDate getCompletionDate() { return completionDate; }
    public void setCompletionDate(LocalDate completionDate) { this.completionDate = completionDate; }

    public String getDetectedTechnologies() { return detectedTechnologies; }
    public void setDetectedTechnologies(String detectedTechnologies) { this.detectedTechnologies = detectedTechnologies; }

    public String getArchitectureType() { return architectureType; }
    public void setArchitectureType(String architectureType) { this.architectureType = architectureType; }

    public ProjectStatus getStatus() { return status; }
    public void setStatus(ProjectStatus status) { this.status = status; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public List<ProjectModule> getModules() { return modules; }
    public void setModules(List<ProjectModule> modules) { this.modules = modules; }

    public void addModule(ProjectModule module) {
        modules.add(module);
        module.setProject(this);
    }
}
