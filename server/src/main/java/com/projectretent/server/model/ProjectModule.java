package com.projectretent.server.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "project_modules")
public class ProjectModule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id")
    @JsonIgnore
    private Project project;

    @Column(nullable = false)
    private String name; // e.g. "AuthController", "OrderProcessingService", "ProductCatalogAPI"

    @Enumerated(EnumType.STRING)
    private ModuleLayer moduleLayer; // CONTROLLER, SERVICE, REPOSITORY, ROUTE, MIDDLEWARE, UI_COMPONENT, DATABASE_MODEL, CONFIG

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(columnDefinition = "TEXT")
    private String keyFiles; // e.g. ["src/main/java/.../AuthController.java"]

    @Column(columnDefinition = "TEXT")
    private String codeEvidence; // e.g. "@GetMapping(\"/api/items\")\npublic List<Item> getItems() { ... }"

    private String detectedLanguage; // Java, TypeScript, JavaScript, Python, etc.

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
        name = "module_skills",
        joinColumns = @JoinColumn(name = "module_id"),
        inverseJoinColumns = @JoinColumn(name = "skill_id")
    )
    private Set<Skill> skills = new HashSet<>();

    public enum ModuleLayer {
        CONTROLLER,
        SERVICE,
        REPOSITORY,
        ROUTE,
        MIDDLEWARE,
        UI_COMPONENT,
        DATABASE_MODEL,
        CONFIG,
        GENERAL
    }

    public ProjectModule() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Project getProject() { return project; }
    public void setProject(Project project) { this.project = project; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public ModuleLayer getModuleLayer() { return moduleLayer; }
    public void setModuleLayer(ModuleLayer moduleLayer) { this.moduleLayer = moduleLayer; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getKeyFiles() { return keyFiles; }
    public void setKeyFiles(String keyFiles) { this.keyFiles = keyFiles; }

    public String getCodeEvidence() { return codeEvidence; }
    public void setCodeEvidence(String codeEvidence) { this.codeEvidence = codeEvidence; }

    public String getDetectedLanguage() { return detectedLanguage; }
    public void setDetectedLanguage(String detectedLanguage) { this.detectedLanguage = detectedLanguage; }

    public Set<Skill> getSkills() { return skills; }
    public void setSkills(Set<Skill> skills) { this.skills = skills; }

    public void addSkill(Skill skill) {
        skills.add(skill);
    }
}
