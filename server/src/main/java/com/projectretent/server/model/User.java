package com.projectretent.server.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String email;

    private String targetRole; // e.g. Full Stack Developer, Backend Engineer, Cloud Engineer

    private String password; // plain-text for prototype (use BCrypt in production)

    private LocalDateTime createdAt = LocalDateTime.now();

    public User() {}

    public User(String name, String email, String targetRole) {
        this.name = name;
        this.email = email;
        this.targetRole = targetRole;
        this.createdAt = LocalDateTime.now();
    }

    public User(String name, String email, String targetRole, String password) {
        this.name = name;
        this.email = email;
        this.targetRole = targetRole;
        this.password = password;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getTargetRole() { return targetRole; }
    public void setTargetRole(String targetRole) { this.targetRole = targetRole; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
