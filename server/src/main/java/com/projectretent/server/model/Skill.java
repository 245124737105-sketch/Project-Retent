package com.projectretent.server.model;

import jakarta.persistence.*;

@Entity
@Table(name = "skills")
public class Skill {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String name; // e.g. "JWT Authentication", "JPA Entity Relationships", "RESTful API Design", "State Management"

    private String category; // e.g. "Security", "Database", "Backend Architecture", "Frontend", "Concurrency"

    @Enumerated(EnumType.STRING)
    private Difficulty difficulty = Difficulty.INTERMEDIATE;

    @Column(columnDefinition = "TEXT")
    private String description;

    public enum Difficulty {
        BEGINNER,
        INTERMEDIATE,
        ADVANCED
    }

    public Skill() {}

    public Skill(String name, String category, Difficulty difficulty, String description) {
        this.name = name;
        this.category = category;
        this.difficulty = difficulty;
        this.description = description;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public Difficulty getDifficulty() { return difficulty; }
    public void setDifficulty(Difficulty difficulty) { this.difficulty = difficulty; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
