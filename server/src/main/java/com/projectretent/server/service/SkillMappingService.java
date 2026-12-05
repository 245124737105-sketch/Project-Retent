package com.projectretent.server.service;

import com.projectretent.server.model.*;
import com.projectretent.server.model.ProjectModule.ModuleLayer;
import com.projectretent.server.model.Skill.Difficulty;
import com.projectretent.server.model.SkillGap.GapSeverity;
import com.projectretent.server.repository.SkillGapRepository;
import com.projectretent.server.repository.SkillRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class SkillMappingService {

    private final SkillRepository skillRepository;
    private final SkillGapRepository skillGapRepository;

    public SkillMappingService(SkillRepository skillRepository, SkillGapRepository skillGapRepository) {
        this.skillRepository = skillRepository;
        this.skillGapRepository = skillGapRepository;
    }

    public void mapSkillsAndEstimateGaps(Project project, List<ProjectModule> modules) {
        User user = project.getUser();
        Set<Skill> projectSkills = new HashSet<>();

        for (ProjectModule module : modules) {
            Set<Skill> moduleSkills = inferSkillsForModule(module, project.getDetectedTechnologies());
            for (Skill skill : moduleSkills) {
                module.addSkill(skill);
                projectSkills.add(skill);
            }
        }

        // Calculate skill decay based on project completion date
        long monthsSinceCompletion = 6; // default 6 months if not specified
        if (project.getCompletionDate() != null) {
            monthsSinceCompletion = Math.max(1, ChronoUnit.MONTHS.between(project.getCompletionDate(), LocalDate.now()));
        }

        for (Skill skill : projectSkills) {
            // Ebbinghaus decay model: R = e^(-t / S)
            // Strength factor S varies with skill difficulty: Beginner=12, Intermediate=8, Advanced=5
            double strength = switch (skill.getDifficulty()) {
                case BEGINNER -> 12.0;
                case INTERMEDIATE -> 8.0;
                case ADVANCED -> 5.0;
            };

            double retention = Math.exp(-((double) monthsSinceCompletion) / strength) * 100.0;
            retention = Math.max(20.0, Math.min(95.0, retention));

            GapSeverity severity;
            if (retention < 50.0) {
                severity = GapSeverity.HIGH;
            } else if (retention < 75.0) {
                severity = GapSeverity.MEDIUM;
            } else {
                severity = GapSeverity.LOW;
            }

            // Rule-based Priority Score computation:
            // higher score = higher urgency to review and recover
            double severityWeight = switch (severity) {
                case HIGH -> 1.0;
                case MEDIUM -> 0.7;
                case LOW -> 0.4;
            };
            int priorityScore = (int) Math.round((1.0 - (retention / 100.0)) * severityWeight * 100.0);
            priorityScore = Math.max(1, Math.min(100, priorityScore));

            // Create or update SkillGap record
            Optional<SkillGap> existingGap = user != null
                    ? skillGapRepository.findByUserIdAndSkillId(user.getId(), skill.getId())
                    : Optional.empty();

            SkillGap gap = existingGap.orElse(new SkillGap());
            gap.setUser(user);
            gap.setProject(project);
            gap.setSkill(skill);
            gap.setGapSeverity(severity);
            gap.setRetentionScore(Math.round(retention * 10.0) / 10.0);
            gap.setPriorityScore(priorityScore);
            gap.setDiagnosisNotes("Estimated " + monthsSinceCompletion + " months elapsed since project development. " +
                    "Potential rustiness in " + skill.getName() + " patterns (Priority Index: " + priorityScore + "/100).");
            gap.setVerifiedRecovered(false);

            skillGapRepository.save(gap);
        }
    }

    private Set<Skill> inferSkillsForModule(ProjectModule module, String detectedTech) {
        Set<Skill> skills = new HashSet<>();
        ModuleLayer layer = module.getModuleLayer();

        if (layer == ModuleLayer.CONTROLLER) {
            skills.add(getOrCreateSkill("RESTful API Design", "Backend Architecture", Difficulty.INTERMEDIATE,
                    "Designing resource-oriented REST endpoints, HTTP status codes, and request validation."));
            skills.add(getOrCreateSkill("Request Validation & Error Handling", "Backend Architecture", Difficulty.BEGINNER,
                    "Validating request bodies, path variables, and crafting structured error responses."));
            if (detectedTech != null && detectedTech.contains("Spring Security")) {
                skills.add(getOrCreateSkill("Filter Chain & Security Config", "Security", Difficulty.ADVANCED,
                        "Configuring SecurityFilterChain, CORS, CSRF, and method-level pre-authorization."));
            }
        } else if (layer == ModuleLayer.SERVICE) {
            skills.add(getOrCreateSkill("Business Logic Separation", "Software Engineering", Difficulty.INTERMEDIATE,
                    "Decoupling business logic from presentation and database access layers."));
            skills.add(getOrCreateSkill("Transaction Management", "Database & ORM", Difficulty.ADVANCED,
                    "Handling atomic database operations, ACID properties, and rollback policies."));
            if (detectedTech != null && detectedTech.contains("Message Broker Integration")) {
                skills.add(getOrCreateSkill("Event-Driven Architecture", "Software Engineering", Difficulty.ADVANCED,
                        "Publishing domain events, asynchronous decoupling, and message broker listeners."));
            }
        } else if (layer == ModuleLayer.REPOSITORY || layer == ModuleLayer.DATABASE_MODEL) {
            skills.add(getOrCreateSkill("ORM Entity Relationships", "Database & ORM", Difficulty.INTERMEDIATE,
                    "Modeling One-to-Many, Many-to-Many associations, lazy loading, and cascade rules."));
            skills.add(getOrCreateSkill("SQL & Query Optimization", "Database & ORM", Difficulty.ADVANCED,
                    "Writing efficient indexes, avoiding N+1 query problems, and aggregate queries."));
            if (detectedTech != null && (detectedTech.contains("JPA") || detectedTech.contains("Hibernate"))) {
                skills.add(getOrCreateSkill("JPQL & Named Queries", "Database & ORM", Difficulty.INTERMEDIATE,
                        "Writing type-safe JPQL queries, projections, pagination, and join fetches."));
            }
        } else if (layer == ModuleLayer.MIDDLEWARE) {
            skills.add(getOrCreateSkill("JWT Authentication & Token Lifecycle", "Security", Difficulty.ADVANCED,
                    "Token generation, signature verification, expiration handling, and refresh strategies."));
            skills.add(getOrCreateSkill("Role-Based Access Control (RBAC)", "Security", Difficulty.INTERMEDIATE,
                    "Securing endpoints using roles, authorities, and interceptor filters."));
        } else if (layer == ModuleLayer.UI_COMPONENT) {
            skills.add(getOrCreateSkill("Component Architecture & State", "Frontend", Difficulty.INTERMEDIATE,
                    "Managing reactive UI states, component communication, and re-rendering cycles."));
            skills.add(getOrCreateSkill("Asynchronous HTTP & Reactive Streams", "Frontend", Difficulty.INTERMEDIATE,
                    "Consuming backend REST APIs, handling loading/error states, and RxJS / Promises."));
        } else {
            skills.add(getOrCreateSkill("Modern Build Systems & Packaging", "DevOps & Tooling", Difficulty.BEGINNER,
                    "Managing dependencies, build scripts, and modular code structuring."));
        }

        // Add tech-specific skills
        if (detectedTech != null) {
            if (detectedTech.contains("Spring Boot")) {
                skills.add(getOrCreateSkill("Spring Boot Dependency Injection", "Frameworks", Difficulty.INTERMEDIATE,
                        "Inversion of Control (IoC), Spring Beans, and configuration annotations."));
            }
            if (detectedTech.contains("Angular")) {
                skills.add(getOrCreateSkill("Angular Reactive Forms & Routing", "Frontend", Difficulty.INTERMEDIATE,
                        "Client-side routing with guards and typed reactive form validation."));
            }
            if (detectedTech.contains("MySQL")) {
                skills.add(getOrCreateSkill("Relational Schema Design & Indexing", "Database", Difficulty.INTERMEDIATE,
                        "Designing normalized 3NF schemas, foreign keys, and B-Tree indexes."));
            }
            if (detectedTech.contains("Python")) {
                skills.add(getOrCreateSkill("Pythonic Idioms & Type Hinting", "Programming Languages", Difficulty.INTERMEDIATE,
                        "PEP 8 standards, list comprehensions, type annotations, and context managers."));
            }
        }

        return skills;
    }

    private Skill getOrCreateSkill(String name, String category, Difficulty difficulty, String description) {
        return skillRepository.findByNameIgnoreCase(name).orElseGet(() -> {
            Skill s = new Skill(name, category, difficulty, description);
            return skillRepository.save(s);
        });
    }
}
