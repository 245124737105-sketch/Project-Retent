package com.projectretent.server.config;

import com.projectretent.server.model.*;
import com.projectretent.server.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final ProjectRepository projectRepository;
    private final SkillRepository skillRepository;
    private final ProjectModuleRepository projectModuleRepository;
    private final SkillGapRepository skillGapRepository;

    public DataInitializer(UserRepository userRepository,
                           ProjectRepository projectRepository,
                           SkillRepository skillRepository,
                           ProjectModuleRepository projectModuleRepository,
                           SkillGapRepository skillGapRepository) {
        this.userRepository = userRepository;
        this.projectRepository = projectRepository;
        this.skillRepository = skillRepository;
        this.projectModuleRepository = projectModuleRepository;
        this.skillGapRepository = skillGapRepository;
    }

    @Override
    public void run(String... args) {
        // ── 1. Seed demo user ──────────────────────────────────────────────
        final User demoUser;
        if (userRepository.count() == 0) {
            User newUser = new User("Alex Morgan", "alex.morgan@student.edu", "Full Stack Software Engineer", "student123");
            demoUser = userRepository.save(newUser);
            System.out.println(">>> Demo Student Initialized: alex.morgan@student.edu / student123");
        } else {
            demoUser = userRepository.findAll().get(0);
        }

        // ── 2. Seed demo CampusMart project ───────────────────────────────
        if (projectRepository.count() == 0) {
            Project p = new Project();
            p.setUser(demoUser);
            p.setTitle("CampusMart eCommerce Portal");
            p.setDescription("Full-stack campus e-commerce system with product catalogue, user auth, shopping cart, and order management. Built on Spring Boot + Hibernate with a React frontend.");
            p.setOriginalFilename("campusmart-sample.zip");
            p.setCompletionDate(LocalDate.of(2024, 3, 1));
            p.setDetectedTechnologies("Java, Spring Boot, Hibernate / JPA, MySQL, RESTful APIs, JWT Authentication, Maven, React, Axios, Bootstrap");
            p.setArchitectureType("Layered MVC Architecture");
            p.setStatus(Project.ProjectStatus.DIAGNOSED);
            final Project savedProject = projectRepository.save(p);

            // ── 3. Seed project modules ────────────────────────────────────
            String[][] modules = {
                {"AuthController", "CONTROLLER", "Java", "Handles /api/auth/login and /api/auth/register endpoints with JWT token issuance.", "[\"src/main/java/.../AuthController.java\"]"},
                {"ProductCatalogService", "SERVICE", "Java", "Business logic for product listing, search filtering, and category management.", "[\"src/main/java/.../ProductCatalogService.java\"]"},
                {"OrderProcessingService", "SERVICE", "Java", "Manages order lifecycle: cart to checkout to fulfilment, with transaction boundaries.", "[\"src/main/java/.../OrderProcessingService.java\"]"},
                {"ProductRepository", "REPOSITORY", "Java", "JPA repository for Product entity with custom JPQL queries for search and filtering.", "[\"src/main/java/.../ProductRepository.java\"]"},
                {"UserSecurityConfig", "CONFIG", "Java", "Spring Security configuration: JWT filter chain, CORS, password encoding.", "[\"src/main/java/.../UserSecurityConfig.java\"]"},
                {"ProductCard", "UI_COMPONENT", "JavaScript", "React component displaying product image, name, price, and add-to-cart action.", "[\"src/components/ProductCard.jsx\"]"},
                {"CartContext", "UI_COMPONENT", "JavaScript", "React context provider for shopping cart state management across components.", "[\"src/context/CartContext.jsx\"]"},
                {"schema.sql", "DATABASE_MODEL", "SQL", "MySQL DDL: tables for users, products, orders, order_items with FK constraints.", "[\"src/main/resources/schema.sql\"]"}
            };

            // ── 4. Seed skills ─────────────────────────────────────────────
            String[][] skillDefs = {
                {"RESTful API Design", "Backend Architecture", "ADVANCED", "Design and implementation of REST APIs with proper HTTP semantics, status codes, and versioning."},
                {"JWT Authentication", "Security & Auth", "ADVANCED", "Stateless auth with signed JSON Web Tokens, refresh tokens, and filter chains."},
                {"Hibernate / JPA", "Database & ORM", "INTERMEDIATE", "Object-Relational Mapping, entity relationships, lazy/eager loading, JPQL queries."},
                {"Spring Security", "Security & Auth", "ADVANCED", "Security filter chain configuration, CORS, CSRF, method-level security."},
                {"Transaction Management", "Database & ORM", "INTERMEDIATE", "ACID transactions, @Transactional propagation levels, rollback strategies."},
                {"React Component Design", "Frontend", "INTERMEDIATE", "Functional components, hooks, props, controlled inputs, component lifecycle."},
                {"State Management", "Frontend", "INTERMEDIATE", "Context API or Redux for shared application state across components."},
                {"SQL & Schema Design", "Database & ORM", "INTERMEDIATE", "Relational schema design, normalization, indexes, foreign keys."},
                {"Maven Build Tooling", "DevOps & Tooling", "BEGINNER", "Dependency management, lifecycle phases, plugin configuration."},
                {"Spring Boot Auto-configuration", "Backend Architecture", "INTERMEDIATE", "Convention-over-configuration, starters, embedded Tomcat, application properties."}
            };

            for (String[] sd : skillDefs) {
                if (skillRepository.findByNameIgnoreCase(sd[0]).isEmpty()) {
                    skillRepository.save(new Skill(sd[0], sd[1], Skill.Difficulty.valueOf(sd[2]), sd[3]));
                }
            }

            // Save modules
            for (String[] md : modules) {
                ProjectModule m = new ProjectModule();
                m.setProject(savedProject);
                m.setName(md[0]);
                m.setModuleLayer(ProjectModule.ModuleLayer.valueOf(md[1]));
                m.setDetectedLanguage(md[2]);
                m.setDescription(md[3]);
                m.setKeyFiles(md[4]);
                projectModuleRepository.save(m);
            }

            // ── 5. Seed skill gaps (simulated decay) ──────────────────────
            Object[][] gapDefs = {
                // {skillName, severity, retentionScore, priority, notes}
                {"Hibernate / JPA",          "HIGH",   28.0, 90, "Good opportunity to refresh lazy loading and avoiding extra N+1 queries in ProductRepository."},
                {"Transaction Management",   "HIGH",   32.0, 88, "OrderProcessingService uses @Transactional—worth reviewing how rollbacks work on exceptions."},
                {"JWT Authentication",       "HIGH",   41.0, 85, "AuthController issues JWT tokens; a quick review of token verification filters will keep this sharp."},
                {"Spring Security",          "MEDIUM", 55.0, 70, "UserSecurityConfig is set up—worth brushing up on route protection and CORS rules."},
                {"RESTful API Design",       "MEDIUM", 60.0, 65, "API routes look good; a quick refresher on HTTP status codes (201 vs 200) will help."},
                {"State Management",         "MEDIUM", 62.0, 60, "CartContext manages shared state well; good to review context re-render patterns."},
                {"React Component Design",   "LOW",    72.0, 45, "ProductCard is clean and readable; hooks usage is in good shape."},
                {"SQL & Schema Design",      "LOW",    75.0, 40, "Schema.sql is well structured with clear foreign keys."},
                {"Spring Boot Auto-configuration", "LOW", 80.0, 30, "Solid understanding of Spring Boot starters and configuration."},
                {"Maven Build Tooling",      "LOW",    85.0, 20, "Dependency management and Maven build setup look solid."}
            };

            for (Object[] gd : gapDefs) {
                String skillName = (String) gd[0];
                skillRepository.findByNameIgnoreCase(skillName).ifPresent(skill -> {
                    SkillGap gap = new SkillGap();
                    gap.setUser(demoUser);
                    gap.setProject(savedProject);
                    gap.setSkill(skill);
                    gap.setGapSeverity(SkillGap.GapSeverity.valueOf((String) gd[1]));
                    gap.setRetentionScore((Double) gd[2]);
                    gap.setPriorityScore((Integer) gd[3]);
                    gap.setDiagnosisNotes((String) gd[4]);
                    gap.setVerifiedRecovered(false);
                    skillGapRepository.save(gap);
                });
            }

            System.out.println(">>> Demo Project Seeded: CampusMart eCommerce Portal (ID: " + savedProject.getId() + ") with " + gapDefs.length + " skill gaps");

            // ── 6. Seed second demo project: FinPulse Real-Time Analytics API ──
            Project p2 = new Project();
            p2.setUser(demoUser);
            p2.setTitle("FinPulse Real-Time Analytics API");
            p2.setDescription("Event-driven personal finance and expense analytics platform built with Python FastAPI, async SQLAlchemy, Redis caching, Docker, and an Angular TypeScript real-time dashboard.");
            p2.setOriginalFilename("finpulse-analytics.zip");
            p2.setCompletionDate(LocalDate.of(2024, 6, 15));
            p2.setDetectedTechnologies("Python, FastAPI, PostgreSQL, Redis, Docker, Angular, TypeScript, WebSockets, Pytest, OAuth2");
            p2.setArchitectureType("Event-Driven Microservice");
            p2.setStatus(Project.ProjectStatus.DIAGNOSED);
            final Project savedProject2 = projectRepository.save(p2);

            String[][] modules2 = {
                {"TransactionRouter", "ROUTE", "Python", "FastAPI router handling /api/v1/transactions ingestion, pagination, and CSV export.", "[\"app/routers/transactions.py\"]"},
                {"AnomalyDetectionService", "SERVICE", "Python", "Async background worker detecting spending spikes and budget threshold breaches.", "[\"app/services/anomaly_detector.py\"]"},
                {"RedisCacheManager", "MIDDLEWARE", "Python", "Caches real-time portfolio aggregations and rate-limits API endpoints via Redis.", "[\"app/core/redis_cache.py\"]"},
                {"LedgerModels", "DATABASE_MODEL", "Python", "SQLAlchemy async ORM models for accounts, transactions, and recurring rules.", "[\"app/models/ledger.py\"]"},
                {"OAuth2TokenMiddleware", "MIDDLEWARE", "Python", "Verifies OAuth2 bearer tokens and enforces role-based scopes on routes.", "[\"app/core/oauth2.py\"]"},
                {"ExpenseChartComponent", "UI_COMPONENT", "TypeScript", "Angular standalone component rendering real-time cashflow trends over WebSockets.", "[\"frontend/src/app/expense-chart.component.ts\"]"},
                {"Dockerfile", "CONFIG", "Docker", "Multi-stage container build for FastAPI + Uvicorn with healthcheck and non-root user.", "[\"Dockerfile\"]"}
            };

            String[][] skillDefs2 = {
                {"FastAPI Async Endpoints", "Backend Architecture", "ADVANCED", "Async/await request handling, Pydantic validation, dependency injection, and background tasks in FastAPI."},
                {"Redis Caching & Rate Limiting", "Database & ORM", "INTERMEDIATE", "Cache-aside pattern, TTL eviction policies, and sliding-window rate limiting with Redis."},
                {"OAuth2 & Scope Authorization", "Security & Auth", "ADVANCED", "OAuth2 bearer flows, token introspection, and fine-grained permission scopes."},
                {"WebSockets & Real-Time Streams", "Backend Architecture", "INTERMEDIATE", "Bidirectional WebSocket connections, heartbeats, and pub/sub event broadcasting."},
                {"Docker Containerization", "DevOps & Tooling", "INTERMEDIATE", "Multi-stage Dockerfiles, layer caching, healthchecks, and non-root container security."},
                {"Angular Standalone & RxJS", "Frontend", "INTERMEDIATE", "Standalone components, reactive streams with RxJS operators, and subscription lifecycle management."},
                {"Async SQLAlchemy ORM", "Database & ORM", "INTERMEDIATE", "AsyncSession lifecycle, connection pooling, and eager loading with selectinload."},
                {"Pytest Integration Testing", "Software Testing", "BEGINNER", "Async test fixtures, dependency overrides, and isolated test database transactions."}
            };

            for (String[] sd : skillDefs2) {
                if (skillRepository.findByNameIgnoreCase(sd[0]).isEmpty()) {
                    skillRepository.save(new Skill(sd[0], sd[1], Skill.Difficulty.valueOf(sd[2]), sd[3]));
                }
            }

            for (String[] md : modules2) {
                ProjectModule m = new ProjectModule();
                m.setProject(savedProject2);
                m.setName(md[0]);
                m.setModuleLayer(ProjectModule.ModuleLayer.valueOf(md[1]));
                m.setDetectedLanguage(md[2]);
                m.setDescription(md[3]);
                m.setKeyFiles(md[4]);
                projectModuleRepository.save(m);
            }

            Object[][] gapDefs2 = {
                {"FastAPI Async Endpoints",       "HIGH",   31.0, 92, "Worth reviewing how async routes avoid blocking calls in TransactionRouter."},
                {"Redis Caching & Rate Limiting", "HIGH",   38.0, 87, "Good time to practice clearing stale Redis cache entries when data updates."},
                {"OAuth2 & Scope Authorization",  "HIGH",   42.0, 84, "OAuth2TokenMiddleware checks tokens; reviewing permission scopes is a great next step."},
                {"WebSockets & Real-Time Streams","MEDIUM", 56.0, 68, "WebSocket updates work—worth reviewing reconnect and cleanup handling."},
                {"Docker Containerization",       "MEDIUM", 61.0, 62, "Dockerfile builds cleanly; a quick check on .dockerignore will keep images small."},
                {"Angular Standalone & RxJS",     "MEDIUM", 64.0, 58, "ExpenseChartComponent streams live data; good to review unsubscribing cleanly."},
                {"Async SQLAlchemy ORM",          "LOW",    74.0, 42, "LedgerModels async queries look solid."},
                {"Pytest Integration Testing",    "LOW",    82.0, 28, "Good test fixture structure for API endpoints."}
            };

            for (Object[] gd : gapDefs2) {
                String skillName = (String) gd[0];
                skillRepository.findByNameIgnoreCase(skillName).ifPresent(skill -> {
                    SkillGap gap = new SkillGap();
                    gap.setUser(demoUser);
                    gap.setProject(savedProject2);
                    gap.setSkill(skill);
                    gap.setGapSeverity(SkillGap.GapSeverity.valueOf((String) gd[1]));
                    gap.setRetentionScore((Double) gd[2]);
                    gap.setPriorityScore((Integer) gd[3]);
                    gap.setDiagnosisNotes((String) gd[4]);
                    gap.setVerifiedRecovered(false);
                    skillGapRepository.save(gap);
                });
            }

            System.out.println(">>> Demo Project Seeded: FinPulse Real-Time Analytics API (ID: " + savedProject2.getId() + ") with " + gapDefs2.length + " skill gaps");
        }
    }
}

