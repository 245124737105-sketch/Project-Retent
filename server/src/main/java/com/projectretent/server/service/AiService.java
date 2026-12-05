package com.projectretent.server.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.projectretent.server.model.Project;
import com.projectretent.server.model.RecoveryExercise;
import com.projectretent.server.model.RecoveryExercise.ExerciseType;
import com.projectretent.server.model.Skill;
import com.projectretent.server.model.SkillGap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;

@Service
public class AiService {

    @Value("${gemini.api.key:}")
    private String geminiApiKey;

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    public boolean isAiConfigured() {
        return geminiApiKey != null && !geminiApiKey.trim().isEmpty();
    }

    /**
     * Synthesizes personalized recovery exercises tailored to the student's uploaded project.
     * Uses Gemini API if configured, otherwise falls back to smart rule-based synthesis.
     */
    public List<RecoveryExercise> generatePersonalizedExercises(Project project, List<SkillGap> gaps) {
        if (isAiConfigured()) {
            try {
                return callGeminiForExercises(project, gaps);
            } catch (Exception e) {
                System.err.println("Gemini API call failed or timed out; utilizing rule-based synthesizer fallback: " + e.getMessage());
            }
        }
        return synthesizeExercisesRuleBased(project, gaps);
    }

    private List<RecoveryExercise> callGeminiForExercises(Project project, List<SkillGap> gaps) throws Exception {
        String url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=" + geminiApiKey;

        String prompt = "You are an expert software engineering instructor helping a student recover technical skills " +
                "they previously used in an academic project: '" + project.getTitle() + "'. " +
                "Detected stack: " + project.getDetectedTechnologies() + ". " +
                "Target skills needing recovery: " + gaps.stream().map(g -> g.getSkill().getName()).toList() + ". " +
                "Generate 2 practical, high-value code drills with instructions, starter code with a bug or missing feature, " +
                "and the clean solution. Respond strictly in valid JSON format as an array of objects with keys: " +
                "title, skillName, instructions, starterCode, solutionCode.";

        Map<String, Object> body = Map.of(
                "contents", List.of(
                        Map.of("parts", List.of(Map.of("text", prompt)))
                )
        );

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);

        ResponseEntity<String> response = restTemplate.postForEntity(url, entity, String.class);
        if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
            JsonNode root = objectMapper.readTree(response.getBody());
            String text = root.path("candidates").get(0).path("content").path("parts").get(0).path("text").asText();
            
            // Extract JSON array from LLM markdown fences if present
            int startIdx = text.indexOf('[');
            int endIdx = text.lastIndexOf(']');
            if (startIdx != -1 && endIdx != -1) {
                String jsonArray = text.substring(startIdx, endIdx + 1);
                JsonNode arrayNode = objectMapper.readTree(jsonArray);
                List<RecoveryExercise> exercises = new ArrayList<>();
                for (JsonNode node : arrayNode) {
                    RecoveryExercise ex = new RecoveryExercise();
                    ex.setTitle(node.path("title").asText("Project Code Drill"));
                    ex.setInstructions(node.path("instructions").asText());
                    ex.setStarterCode(node.path("starterCode").asText());
                    ex.setSolutionCode(node.path("solutionCode").asText());
                    ex.setExerciseType(ExerciseType.CODE_DRILL);
                    
                    String sName = node.path("skillName").asText();
                    Skill matched = gaps.stream()
                            .map(SkillGap::getSkill)
                            .filter(s -> s.getName().equalsIgnoreCase(sName))
                            .findFirst()
                            .orElse(gaps.get(0).getSkill());
                    ex.setSkill(matched);
                    exercises.add(ex);
                }
                if (!exercises.isEmpty()) return exercises;
            }
        }

        return synthesizeExercisesRuleBased(project, gaps);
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

    private List<RecoveryExercise> synthesizeExercisesRuleBased(Project project, List<SkillGap> gaps) {
        List<RecoveryExercise> exercises = new ArrayList<>();
        String projectDomain = project.getTitle();
        String lang = detectPrimaryLanguage(project);

        for (SkillGap gap : gaps) {
            Skill skill = gap.getSkill();
            RecoveryExercise ex = new RecoveryExercise();
            ex.setSkill(skill);
            ex.setTitle("Targeted Drill: " + skill.getName() + " in " + projectDomain);
            ex.setExerciseType(ExerciseType.CODE_DRILL);

            String sName = skill.getName().toLowerCase();
            if ("PYTHON".equals(lang)) {
                if (sName.contains("jwt") || sName.contains("security") || sName.contains("auth") || sName.contains("oauth")) {
                    ex.setInstructions("Fix the vulnerable Python token verification in " + projectDomain + ". Validate HS256 signatures and expiration before reading claims.");
                    ex.setStarterCode("# " + projectDomain + " - Auth Middleware (Python)\nimport jwt\n\ndef verify_token(token: str, secret: str) -> dict:\n    # TODO: Verify signature instead of disabling verification\n    return jwt.decode(token, options={\"verify_signature\": False})");
                    ex.setSolutionCode("import jwt\n\ndef verify_token(token: str, secret: str) -> dict:\n    return jwt.decode(token, secret, algorithms=[\"HS256\"])");
                } else if (sName.contains("orm") || sName.contains("sql") || sName.contains("database") || sName.contains("redis") || sName.contains("cach")) {
                    ex.setInstructions("Eliminate N+1 database queries in " + projectDomain + " by eager-loading child records with SQLAlchemy selectinload.");
                    ex.setStarterCode("# " + projectDomain + " - Repository (Python)\nfrom sqlalchemy import select\n\nasync def fetch_accounts(session):\n    # TODO: Eager-load transactions to prevent N+1 queries\n    stmt = select(Account)\n    return (await session.execute(stmt)).scalars().all()");
                    ex.setSolutionCode("from sqlalchemy import select\nfrom sqlalchemy.orm import selectinload\n\nasync def fetch_accounts(session):\n    stmt = select(Account).options(selectinload(Account.transactions))\n    return (await session.execute(stmt)).scalars().all()");
                } else if (sName.contains("rest") || sName.contains("api") || sName.contains("fastapi") || sName.contains("flask") || sName.contains("endpoint")) {
                    ex.setInstructions("Refactor the Python REST endpoint in " + projectDomain + " to validate input and return HTTP 201 Created.");
                    ex.setStarterCode("# " + projectDomain + " - REST Endpoint (Python)\n@app.post(\"/api/v1/items\")\nasync def create_item(payload: dict):\n    # TODO: Validate non-empty payload and return 201 Created\n    return await service.create(payload)");
                    ex.setSolutionCode("from fastapi import HTTPException, status\n\n@app.post(\"/api/v1/items\", status_code=status.HTTP_201_CREATED)\nasync def create_item(payload: ItemCreate):\n    if not payload.name.strip():\n        raise HTTPException(status_code=400, detail=\"Name required\")\n    return await service.create(payload)");
                } else {
                    ex.setInstructions("Resolve the implementation rustiness in " + skill.getName() + " for " + projectDomain + " with clean Python validation and error handling.");
                    ex.setStarterCode("# " + projectDomain + " - " + skill.getName() + " (Python)\ndef execute_task(payload: dict) -> dict:\n    # TODO: Validate payload and handle errors cleanly\n    return payload");
                    ex.setSolutionCode("def execute_task(payload: dict) -> dict:\n    if not payload:\n        raise ValueError(\"Payload cannot be empty\")\n    return {\"status\": \"verified\", \"data\": payload}");
                }
            } else if ("JS_TS".equals(lang)) {
                ex.setInstructions("Resolve the implementation rustiness in " + skill.getName() + " for " + projectDomain + " using clean TypeScript/Node.js error handling.");
                ex.setStarterCode("// " + projectDomain + " - " + skill.getName() + "\nexport async function handleRequest(payload: any) {\n  // TODO: Validate input and return proper HTTP status\n  return payload;\n}");
                ex.setSolutionCode("export async function handleRequest(payload: any) {\n  if (!payload) throw new Error('Invalid payload');\n  return { status: 201, data: payload };\n}");
            } else if (sName.contains("jwt") || sName.contains("security")) {
                ex.setInstructions("Fix the vulnerable token verification in " + projectDomain + ". Validate HMAC SHA-256 signatures before reading claims.");
                ex.setStarterCode("// " + projectDomain + " - Security Filter\npublic Claims parseToken(String token, String secret) {\n    // TODO: Verify signature before extracting claims\n    return Jwts.parser().parseClaimsJwt(token).getBody();\n}");
                ex.setSolutionCode("public Claims parseToken(String token, String secret) {\n    return Jwts.parserBuilder()\n        .setSigningKey(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8)))\n        .build()\n        .parseClaimsJws(token)\n        .getBody();\n}");
            } else if (sName.contains("jpa") || sName.contains("orm") || sName.contains("query")) {
                ex.setInstructions("Eliminate N+1 database queries in " + projectDomain + " by leveraging a JPQL JOIN FETCH on related child entities.");
                ex.setStarterCode("@Query(\"SELECT e FROM Entity e\") // TODO: Add JOIN FETCH for related records\nList<Entity> findAllRecords();");
                ex.setSolutionCode("@Query(\"SELECT e FROM Entity e JOIN FETCH e.children WHERE e.active = true\")\nList<Entity> findAllRecords();");
            } else if (sName.contains("rest") || sName.contains("api") || sName.contains("error")) {
                ex.setInstructions("Refactor the endpoint to conform to HTTP semantics: return 201 Created and set the Location header URI for the newly created resource.");
                ex.setStarterCode("@PostMapping\npublic Resource create(@RequestBody Resource r) {\n    // TODO: Return ResponseEntity.created(uri)\n    return repository.save(r);\n}");
                ex.setSolutionCode("@PostMapping\npublic ResponseEntity<Resource> create(@Valid @RequestBody Resource r) {\n    Resource saved = repository.save(r);\n    URI location = ServletUriComponentsBuilder.fromCurrentRequest().path(\"/{id}\").buildAndExpand(saved.getId()).toUri();\n    return ResponseEntity.created(location).body(saved);\n}");
            } else {
                ex.setInstructions("Resolve the implementation rustiness in " + skill.getName() + " to meet production readiness standards.");
                ex.setStarterCode("// TODO: Implement robust handling for " + skill.getName() + "\npublic void execute() {\n    // Implement solution\n}");
                ex.setSolutionCode("public void execute() {\n    // Validated implementation with structured error handling\n}");
            }

            exercises.add(ex);
        }

        return exercises;
    }
}
