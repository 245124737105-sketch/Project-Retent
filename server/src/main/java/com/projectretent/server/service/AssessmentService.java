package com.projectretent.server.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.projectretent.server.model.*;
import com.projectretent.server.model.Assessment.AssessmentStatus;
import com.projectretent.server.model.Assessment.AssessmentType;
import com.projectretent.server.model.AssessmentQuestion.QuestionType;
import com.projectretent.server.model.SkillGap.GapSeverity;
import com.projectretent.server.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class AssessmentService {

    private final AssessmentRepository assessmentRepository;
    private final AssessmentQuestionRepository questionRepository;
    private final SkillGapRepository skillGapRepository;
    private final ProjectRepository projectRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public AssessmentService(AssessmentRepository assessmentRepository,
                             AssessmentQuestionRepository questionRepository,
                             SkillGapRepository skillGapRepository,
                             ProjectRepository projectRepository) {
        this.assessmentRepository = assessmentRepository;
        this.questionRepository = questionRepository;
        this.skillGapRepository = skillGapRepository;
        this.projectRepository = projectRepository;
    }

    @Transactional
    public Assessment createDiagnosticAssessment(Long projectId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new IllegalArgumentException("Project not found: " + projectId));

        Assessment assessment = new Assessment();
        assessment.setProject(project);
        assessment.setUser(project.getUser());
        assessment.setAssessmentType(AssessmentType.DIAGNOSTIC);
        assessment.setStatus(AssessmentStatus.IN_PROGRESS);
        assessment.setCreatedAt(LocalDateTime.now());
        assessment = assessmentRepository.save(assessment);

        List<SkillGap> gaps = skillGapRepository.findByProjectId(projectId);
        if (gaps.isEmpty() && project.getUser() != null) {
            gaps = skillGapRepository.findByUserId(project.getUser().getId());
        }

        // Adaptive Prioritization: Sort gaps so HIGH severity/priority gaps are tested first
        List<SkillGap> sortedGaps = gaps.stream()
                .sorted((g1, g2) -> {
                    int p1 = g1.getPriorityScore() != null ? g1.getPriorityScore() : 50;
                    int p2 = g2.getPriorityScore() != null ? g2.getPriorityScore() : 50;
                    return Integer.compare(p2, p1); // descending priority
                })
                .collect(Collectors.toList());

        int count = 0;
        for (SkillGap gap : sortedGaps) {
            if (count >= 10) break;
            AssessmentQuestion q = buildQuestionForSkill(gap.getSkill(), project);
            assessment.addQuestion(q);
            questionRepository.save(q);
            count++;

            // If it's a critical HIGH severity gap, add a second code-debugging drill if under limit
            if (gap.getGapSeverity() == GapSeverity.HIGH && count < 10) {
                AssessmentQuestion q2 = buildVerificationQuestionForSkill(gap.getSkill(), project);
                assessment.addQuestion(q2);
                questionRepository.save(q2);
                count++;
            }
        }

        assessment.setTotalQuestions(assessment.getQuestions().size());
        return assessmentRepository.save(assessment);
    }

    @Transactional
    public Assessment createReassessment(Long projectId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new IllegalArgumentException("Project not found: " + projectId));

        Assessment assessment = new Assessment();
        assessment.setProject(project);
        assessment.setUser(project.getUser());
        assessment.setAssessmentType(AssessmentType.REASSESSMENT);
        assessment.setStatus(AssessmentStatus.IN_PROGRESS);
        assessment.setCreatedAt(LocalDateTime.now());
        assessment = assessmentRepository.save(assessment);

        // Fetch remaining unverified skill gaps
        List<SkillGap> gaps = skillGapRepository.findByProjectId(projectId);
        if (gaps.isEmpty() && project.getUser() != null) {
            gaps = skillGapRepository.findByUserId(project.getUser().getId());
        }

        List<SkillGap> targetGaps = gaps.stream()
                .filter(g -> !Boolean.TRUE.equals(g.getVerifiedRecovered()))
                .collect(Collectors.toList());
        if (targetGaps.isEmpty()) {
            targetGaps = gaps;
        }

        int count = 0;
        for (SkillGap g : targetGaps) {
            if (count >= 10) break;
            AssessmentQuestion q = buildVerificationQuestionForSkill(g.getSkill(), project);
            assessment.addQuestion(q);
            questionRepository.save(q);
            count++;
        }

        assessment.setTotalQuestions(assessment.getQuestions().size());
        return assessmentRepository.save(assessment);
    }

    @Transactional
    public Assessment submitAssessment(Long assessmentId, Map<Long, Integer> answers) {
        Assessment assessment = assessmentRepository.findById(assessmentId)
                .orElseThrow(() -> new IllegalArgumentException("Assessment not found: " + assessmentId));

        int correctCount = 0;
        List<AssessmentQuestion> questions = questionRepository.findByAssessmentId(assessmentId);

        for (AssessmentQuestion q : questions) {
            Integer selected = answers.get(q.getId());
            if (selected != null) {
                q.setUserSelectedOptionIndex(selected);
                boolean correct = selected.equals(q.getCorrectOptionIndex());
                q.setIsCorrect(correct);
                if (correct) {
                    correctCount++;
                }

                // Update skill gap retention based on answer
                updateSkillRetentionAfterAssessment(assessment, q.getSkill(), correct);
                questionRepository.save(q);
            }
        }

        double score = questions.isEmpty() ? 0.0 : ((double) correctCount / questions.size()) * 100.0;
        double roundedScore = Math.round(score * 10.0) / 10.0;
        assessment.setCorrectAnswers(correctCount);
        assessment.setTotalQuestions(questions.size());
        assessment.setScorePercentage(roundedScore);
        assessment.setStatus(AssessmentStatus.COMPLETED);
        assessment.setCompletedAt(LocalDateTime.now());

        // Dynamic feedback generation
        String feedback;
        if (roundedScore >= 80.0) {
            feedback = "Excellent! Strong foundational retention observed across diagnosed architecture layers. Minor refreshers recommended.";
        } else if (roundedScore >= 60.0) {
            feedback = "Moderate skill decay detected in specific module boundaries. Targeted recovery exercises have been synthesized.";
        } else {
            feedback = "Significant knowledge gaps detected in core implementation details. Full recovery exercises plan recommended.";
        }
        assessment.setFeedback(feedback);

        if (assessment.getProject() != null) {
            if (assessment.getAssessmentType() == AssessmentType.DIAGNOSTIC) {
                assessment.getProject().setStatus(Project.ProjectStatus.DIAGNOSED);
            } else if (score >= 70.0) {
                assessment.getProject().setStatus(Project.ProjectStatus.VERIFIED);
            }
            projectRepository.save(assessment.getProject());
        }

        return assessmentRepository.save(assessment);
    }

    private void updateSkillRetentionAfterAssessment(Assessment assessment, Skill skill, boolean answeredCorrectly) {
        if (skill == null || assessment.getUser() == null) return;

        Optional<SkillGap> gapOpt = skillGapRepository.findByUserIdAndSkillId(assessment.getUser().getId(), skill.getId());
        if (gapOpt.isPresent()) {
            SkillGap gap = gapOpt.get();
            if (answeredCorrectly) {
                double newScore = Math.min(100.0, gap.getRetentionScore() + 30.0);
                gap.setRetentionScore(Math.round(newScore * 10.0) / 10.0);
                if (assessment.getAssessmentType() == AssessmentType.REASSESSMENT) {
                    gap.setVerifiedRecovered(true);
                    double boostedScore = Math.min(100.0, Math.max(85.0, gap.getRetentionScore() + 40.0));
                    gap.setRetentionScore(Math.round(boostedScore * 10.0) / 10.0);
                    gap.setGapSeverity(GapSeverity.LOW);
                    gap.setPriorityScore(Math.max(5, (gap.getPriorityScore() != null ? gap.getPriorityScore() : 50) - 50));
                    gap.setDiagnosisNotes("Nice work! Skill verified through your post-practice quiz.");
                } else if (newScore >= 75.0) {
                    gap.setGapSeverity(GapSeverity.LOW);
                    gap.setPriorityScore(Math.max(5, (gap.getPriorityScore() != null ? gap.getPriorityScore() : 50) - 40));
                }
            } else {
                double newScore = Math.max(15.0, gap.getRetentionScore() - 15.0);
                gap.setRetentionScore(Math.round(newScore * 10.0) / 10.0);
                gap.setGapSeverity(GapSeverity.HIGH);
                gap.setPriorityScore(Math.min(100, (gap.getPriorityScore() != null ? gap.getPriorityScore() : 50) + 25));
                gap.setDiagnosisNotes("Worth a quick refresher—try the practice exercise for this topic.");
            }
            gap.setUpdatedAt(LocalDateTime.now());
            skillGapRepository.save(gap);
        }
    }

    private String detectPrimaryLanguage(Project project) {
        if (project == null) return "JAVA";
        String tech = (project.getDetectedTechnologies() != null ? project.getDetectedTechnologies() : "").toLowerCase();
        boolean hasPython = tech.contains("python") || tech.contains("fastapi") || tech.contains("flask") || tech.contains("django");
        boolean hasJava = tech.contains("java") || tech.contains("spring");
        boolean hasJsTs = tech.contains("node") || tech.contains("express") || tech.contains("typescript") || tech.contains("javascript");

        if (hasPython && !hasJava) return "PYTHON";
        if (hasJsTs && !hasJava && !hasPython) return "JS_TS";
        if (hasPython && project.getTitle() != null && !project.getTitle().toLowerCase().contains("campusmart")) return "PYTHON";
        return "JAVA";
    }

    private AssessmentQuestion buildQuestionForSkill(Skill skill, Project project) {
        AssessmentQuestion q = new AssessmentQuestion();
        q.setSkill(skill);

        String skillName = skill != null ? skill.getName().toLowerCase() : "";
        String lang = detectPrimaryLanguage(project);
        String projectTitle = project != null ? project.getTitle() : "this project";

        if ("PYTHON".equals(lang)) {
            if (skillName.contains("jwt") || skillName.contains("security") || skillName.contains("auth") || skillName.contains("oauth")) {
                q.setTitle("Python JWT / OAuth2 Signature Verification (" + projectTitle + ")");
                q.setQuestionType(QuestionType.CODE_DEBUGGING);
                q.setPrompt("A Python API endpoint decodes bearer tokens without rejecting forged claims. What is the bug in this PyJWT snippet?");
                q.setCodeSnippet("# auth_middleware.py\npayload = jwt.decode(token, options={\"verify_signature\": False})");
                q.setOptionsJson(toJson(List.of(
                        "verify_signature=False disables cryptographic validation; pass SECRET_KEY and algorithms=[\"HS256\"]",
                        "PyJWT automatically verifies signatures whenever an Authorization header is present",
                        "JWT tokens in Python must be pickled before decoding",
                        "Replace HS256 with Base64 URL encoding to prevent tampering"
                )));
                q.setCorrectOptionIndex(0);
                q.setExplanation("Disabling signature verification allows attackers to forge arbitrary claims. Always verify with the signing key and explicit allowed algorithms.");
            } else if (skillName.contains("orm") || skillName.contains("sql") || skillName.contains("database") || skillName.contains("redis") || skillName.contains("cach")) {
                q.setTitle("Python ORM N+1 Queries & Cache Consistency (" + projectTitle + ")");
                q.setQuestionType(QuestionType.CODE_DEBUGGING);
                q.setPrompt("Fetching 100 parent records in SQLAlchemy triggers 101 database queries when accessing child items. What is the clean fix?");
                q.setCodeSnippet("# repository.py\nstmt = select(Account)\naccounts = (await session.execute(stmt)).scalars().all()");
                q.setOptionsJson(toJson(List.of(
                        "Attach .options(selectinload(Account.transactions)) to eager-load relationships in one batched query",
                        "Call session.commit() inside the loop for every account",
                        "Disable async pooling and open a new SQLite file per request",
                        "Store all database rows in global Python module lists"
                )));
                q.setCorrectOptionIndex(0);
                q.setExplanation("SQLAlchemy's selectinload() emits a single IN-clause query for child rows, eliminating N+1 round-trips cleanly.");
            } else if (skillName.contains("rest") || skillName.contains("api") || skillName.contains("fastapi") || skillName.contains("flask") || skillName.contains("endpoint") || skillName.contains("route")) {
                q.setTitle("Python REST API Status Codes & Validation (" + projectTitle + ")");
                q.setQuestionType(QuestionType.CODE_DEBUGGING);
                q.setPrompt("In a Python FastAPI / Flask REST endpoint that creates a new resource, which pattern is most semantically correct?");
                q.setCodeSnippet("@app.post(\"/api/v1/items\", status_code=???)\nasync def create_item(payload: ItemCreate):\n    return await service.create(payload)");
                q.setOptionsJson(toJson(List.of(
                        "Return HTTP 201 Created (status.HTTP_201_CREATED) with Pydantic schema validation",
                        "Return HTTP 200 OK for every POST, PUT, and DELETE request",
                        "Use @app.get(\"/api/v1/items/create\") so browsers can bookmark creation",
                        "Catch all exceptions and return HTTP 200 with {\"error\": true}"
                )));
                q.setCorrectOptionIndex(0);
                q.setExplanation("RFC 7231 specifies 201 Created for resource creation, and FastAPI Pydantic models validate incoming JSON before the handler runs.");
            } else if (skillName.contains("async") || skillName.contains("websocket") || skillName.contains("stream")) {
                q.setTitle("Python Async Event Loop Non-Blocking I/O (" + projectTitle + ")");
                q.setQuestionType(QuestionType.CODE_DEBUGGING);
                q.setPrompt("An async def FastAPI endpoint freezes all concurrent requests whenever it calls an external API. What is the root cause?");
                q.setCodeSnippet("@app.get(\"/api/rates\")\nasync def get_rates():\n    res = requests.get(\"https://api.example.com/rates\")\n    return res.json()");
                q.setOptionsJson(toJson(List.of(
                        "requests.get() is synchronous blocking I/O; use await httpx.AsyncClient().get(...) instead",
                        "FastAPI cannot handle more than one async def route per file",
                        "Python async functions must omit the return statement",
                        "JSON parsing blocks the GIL permanently unless using Flask"
                )));
                q.setCorrectOptionIndex(0);
                q.setExplanation("Calling blocking libraries like requests inside an async def coroutine stalls the entire asyncio event loop. Use an async HTTP client like httpx.");
            } else if (skillName.contains("docker")) {
                q.setTitle("Docker Multi-Stage Build & Container Security (" + projectTitle + ")");
                q.setQuestionType(QuestionType.ARCHITECTURE_REASONING);
                q.setPrompt("How should a Python service Dockerfile be structured to minimize image size and attack surface in production?");
                q.setCodeSnippet(null);
                q.setOptionsJson(toJson(List.of(
                        "Use a multi-stage build, copy only runtime dependencies, add .dockerignore, and switch to a non-root USER",
                        "Run apt-get upgrade and pip install as root in a single monolithic ubuntu:latest stage",
                        "Bake .env secrets and .git history directly into the container image",
                        "Run the container with --privileged so Uvicorn can bind port 8000"
                )));
                q.setCorrectOptionIndex(0);
                q.setExplanation("Multi-stage builds strip build tools, .dockerignore prevents leaking local artifacts, and non-root USER limits container privilege escalation.");
            } else if (skillName.contains("pytest") || skillName.contains("test")) {
                q.setTitle("Pytest Isolated Integration Testing (" + projectTitle + ")");
                q.setQuestionType(QuestionType.CONCEPTUAL_MCQ);
                q.setPrompt("When testing FastAPI/Python endpoints with Pytest, how do you swap the production database or auth dependency cleanly?");
                q.setCodeSnippet(null);
                q.setOptionsJson(toJson(List.of(
                        "Use app.dependency_overrides[...] inside a Pytest fixture and roll back test transactions",
                        "Edit production settings.py manually before running pytest",
                        "Skip database tests and only assert 200 on mocked strings",
                        "Run tests directly against the live production database"
                )));
                q.setCorrectOptionIndex(0);
                q.setExplanation("dependency_overrides lets Pytest inject an isolated test session/mock cleanly without modifying application code.");
            } else {
                q.setTitle((skill != null ? skill.getName() : "Python Architecture") + " (" + projectTitle + ")");
                q.setQuestionType(QuestionType.CONCEPTUAL_MCQ);
                q.setPrompt("In " + projectTitle + ", which practice best upholds maintainability for " + (skill != null ? skill.getName() : "Python services") + "?");
                q.setCodeSnippet(null);
                q.setOptionsJson(toJson(List.of(
                        "Separating routers, service logic, and data models with explicit type hints and validation",
                        "Putting SQL queries, HTTP routing, and business logic in one main.py script",
                        "Disabling input validation to reduce boilerplate",
                        "Hardcoding API keys directly in Python source files"
                )));
                q.setCorrectOptionIndex(0);
                q.setExplanation("Clean separation between routers, services, and models keeps Python APIs modular, testable, and resilient.");
            }
            return q;
        }

        if ("JS_TS".equals(lang)) {
            if (skillName.contains("rest") || skillName.contains("api")) {
                q.setTitle("Node/Express REST Status & Validation (" + projectTitle + ")");
                q.setQuestionType(QuestionType.CODE_DEBUGGING);
                q.setPrompt("In an Express/TypeScript API route creating a resource, which response pattern is most semantically accurate?");
                q.setCodeSnippet("app.post('/api/items', async (req, res) => {\n  const created = await service.create(req.body);\n  return res.status(???).json(created);\n});");
                q.setOptionsJson(toJson(List.of(
                        "201 Created with validated request payload and error-handling middleware",
                        "200 OK for all mutations without input validation",
                        "500 Internal Server Error when validation fails",
                        "Use app.get() for resource creation"
                )));
                q.setCorrectOptionIndex(0);
                q.setExplanation("HTTP 201 Created signals successful resource creation, paired with schema validation for malformed inputs.");
                return q;
            }
        }

        if (skillName.contains("jwt") || skillName.contains("security") || skillName.contains("auth") || skillName.contains("filter")) {
            q.setTitle("JWT Secret Signing & Tamper Verification");
            q.setQuestionType(QuestionType.CODE_DEBUGGING);
            q.setPrompt("A developer discovers users can modify claims in a JWT token without server rejection. What is the bug in the code snippet below?");
            q.setCodeSnippet("// JwtAuthFilter.java\nString token = req.getHeader(\"Authorization\").substring(7);\nClaims claims = Jwts.parser().parseClaimsJwt(token).getBody();");
            q.setOptionsJson(toJson(List.of(
                    "parseClaimsJwt parses unsigned tokens; parseSignedClaims / setSigningKey must be used with a verified secret key",
                    "The Authorization header substring must start at index 6, not 7",
                    "JWT tokens cannot be verified on the server side without a Redis session database",
                    "The token must be decoded using Base64 before calling the Jwts parser"
            )));
            q.setCorrectOptionIndex(0);
            q.setExplanation("Calling parseClaimsJwt() accepts untrusted unsigned tokens. Production security requires cryptographic signature verification with a secret or public key.");
        } else if (skillName.contains("lazy") || skillName.contains("orm") || skillName.contains("entity") || skillName.contains("jpql")) {
            q.setTitle("JPA Lazy Loading vs N+1 Select Problem");
            q.setQuestionType(QuestionType.CODE_DEBUGGING);
            q.setPrompt("An application fetching 100 Orders with customer details generates 101 distinct SQL select queries. What is the optimal JPQL fix?");
            q.setCodeSnippet("// OrderRepository.java\n@Query(\"SELECT o FROM Order o\") // executes 1 + N queries\nList<Order> findAllOrdersWithCustomers();");
            q.setOptionsJson(toJson(List.of(
                    "Use 'SELECT o FROM Order o JOIN FETCH o.customer' to load relationships in a single SQL query",
                    "Change FetchType from LAZY to EAGER on all entity fields globally",
                    "Add @Cacheable to getCustomer() method to cache rows in memory",
                    "Set spring.jpa.hibernate.batch_size=100 and leave the query unchanged"
            )));
            q.setCorrectOptionIndex(0);
            q.setExplanation("JOIN FETCH instructs JPA/Hibernate to initialize the associated entity in the exact same SQL query via an inner/left join, completely eliminating N+1 queries.");
        } else if (skillName.contains("rest") || skillName.contains("api") || skillName.contains("validation")) {
            q.setTitle("REST Semantics & HTTP Status Code Conventions");
            q.setQuestionType(QuestionType.CONCEPTUAL_MCQ);
            q.setPrompt("When an API endpoint successfully creates a new resource from a POST request, which HTTP response code is most semantically correct?");
            q.setCodeSnippet("@PostMapping(\"/api/orders\")\npublic ResponseEntity<Order> createOrder(@RequestBody OrderDto dto) {\n    Order saved = orderService.create(dto);\n    return ResponseEntity.???().body(saved);\n}");
            q.setOptionsJson(toJson(List.of(
                    "201 Created (with a Location header specifying the new resource URI)",
                    "200 OK (simple success status)",
                    "204 No Content (operation finished with no data required)",
                    "202 Accepted (asynchronous processing initiated)"
            )));
            q.setCorrectOptionIndex(0);
            q.setExplanation("Per RFC 7231, 201 Created indicates the primary resource was successfully created and should provide a Location header pointing to the new entity.");
        } else if (skillName.contains("transaction") || skillName.contains("business logic")) {
            q.setTitle("Declarative Transaction Rollback Boundaries");
            q.setQuestionType(QuestionType.CODE_DEBUGGING);
            q.setPrompt("By default in Spring Boot, which exception type triggers an automatic transaction rollback in a @Transactional method?");
            q.setCodeSnippet("@Transactional\npublic void transferFunds(Account from, Account to, BigDecimal amount) throws InsufficientFundsException {\n    // deduct and credit accounts\n}");
            q.setOptionsJson(toJson(List.of(
                    "Only Unchecked / RuntimeExceptions (e.g. NullPointerException, IllegalArgumentException)",
                    "All checked and unchecked exceptions unconditionally",
                    "Only IOExceptions and SQLExceptions",
                    "Transactions never roll back unless rollbackOn() is explicitly declared"
            )));
            q.setCorrectOptionIndex(0);
            q.setExplanation("By default, @Transactional only rolls back on unchecked (RuntimeException and Error). To roll back on checked exceptions, declare @Transactional(rollbackFor = Exception.class).");
        } else if (skillName.contains("angular") || skillName.contains("component") || skillName.contains("reactive")) {
            q.setTitle("Angular Subscription Lifecycle & Memory Leaks");
            q.setQuestionType(QuestionType.CODE_DEBUGGING);
            q.setPrompt("A component subscribes to an infinite WebSocket/HTTP stream. What is the modern pattern to ensure no memory leak occurs on destruction?");
            q.setCodeSnippet("export class DashboardComponent implements OnInit {\n  ngOnInit() {\n    this.metricService.stream().subscribe(data => this.data = data);\n  }\n}");
            q.setOptionsJson(toJson(List.of(
                    "Use takeUntilDestroyed() or the async pipe (| async) in the template",
                    "Angular automatically cancels all subscriptions when a component unmounts",
                    "Set the observable variable to null in ngOnDestroy",
                    "Call window.location.reload() periodically"
            )));
            q.setCorrectOptionIndex(0);
            q.setExplanation("Using takeUntilDestroyed() or the async pipe ensures observable streams are safely cleaned up when the component lifecycle ends.");
        } else if (skillName.contains("event") || skillName.contains("broker") || skillName.contains("message")) {
            q.setTitle("Asynchronous Event Decoupling");
            q.setQuestionType(QuestionType.ARCHITECTURE_REASONING);
            q.setPrompt("When an order is created, the system must notify shipping, analytics, and billing. Which architecture avoids cascading network delays?");
            q.setCodeSnippet(null);
            q.setOptionsJson(toJson(List.of(
                    "Publish an OrderCreated event to a message broker (RabbitMQ/Kafka) where services consume asynchronously",
                    "Make sequential blocking HTTP calls to shipping, analytics, and billing in one controller method",
                    "Allow shipping and billing services to query the order database table directly every second",
                    "Store all three services in one monolith and manage them with Java thread pools"
            )));
            q.setCorrectOptionIndex(0);
            q.setExplanation("Publishing domain events to a message queue guarantees loose coupling, resilient retries, and high throughput without blocking client requests.");
        } else {
            q.setTitle((skill != null ? skill.getName() : "Software Architecture") + " Principles");
            q.setQuestionType(QuestionType.CONCEPTUAL_MCQ);
            q.setPrompt("When designing enterprise software using " + (skill != null ? skill.getName() : "clean architecture") + ", which engineering principle is primary?");
            q.setCodeSnippet(null);
            q.setOptionsJson(toJson(List.of(
                    "Separation of concerns, loose coupling, and clear layer boundaries",
                    "Writing all business rules and database queries directly in the UI layer",
                    "Avoiding unit tests in favor of manual production testing",
                    "Hardcoding database connection secrets in source control"
            )));
            q.setCorrectOptionIndex(0);
            q.setExplanation("Separation of concerns ensures modularity, high testability, and long-term project maintainability.");
        }

        return q;
    }

    private AssessmentQuestion buildVerificationQuestionForSkill(Skill skill, Project project) {
        AssessmentQuestion q = new AssessmentQuestion();
        q.setSkill(skill);
        String lang = detectPrimaryLanguage(project);
        String skillLabel = skill != null ? skill.getName() : "Competency";
        q.setTitle("Critical Code Review: " + skillLabel);
        q.setQuestionType(QuestionType.CODE_DEBUGGING);
        q.setPrompt("Review this defensive implementation handling " + skillLabel + ". Is it safe for production deployment?");

        if ("PYTHON".equals(lang)) {
            q.setCodeSnippet("# Defensive Validation Guard (Python)\nif not payload or not str(payload).strip():\n    raise HTTPException(status_code=400, detail=\"Payload cannot be empty\")");
        } else if ("JS_TS".equals(lang)) {
            q.setCodeSnippet("// Defensive Validation Guard (TypeScript/Node)\nif (!payload || !payload.trim()) {\n  return res.status(400).json({ error: 'Payload cannot be empty' });\n}");
        } else {
            q.setCodeSnippet("// Defensive Validation Guard\nif (payload == null || payload.isBlank()) {\n    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, \"Payload cannot be empty\");\n}");
        }

        q.setOptionsJson(toJson(List.of(
                "Yes, safely validates input early and responds with RFC standard 400 Bad Request",
                "No, input validation should always return 500 Internal Server Error",
                "No, client validation is obsolete when using relational databases",
                "No, exceptions should never be thrown from controller layers"
        )));
        q.setCorrectOptionIndex(0);
        q.setExplanation("Early input validation rejects malformed requests with 400 Bad Request before database queries or transactions occur, saving system resources.");
        return q;
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return "[]";
        }
    }
}
