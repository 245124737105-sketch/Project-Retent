package com.projectretent.server.service;

import com.projectretent.server.model.Project;
import com.projectretent.server.model.ProjectModule;
import com.projectretent.server.model.ProjectModule.ModuleLayer;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

@Service
public class CodeAnalysisService {

    public static class AnalysisResult {
        public Set<String> detectedTechnologies = new LinkedHashSet<>();
        public String architectureType = "Client-Server Monolith";
        public List<ProjectModule> modules = new ArrayList<>();
    }

    public AnalysisResult analyzeProject(Path projectRoot, Project project) {
        AnalysisResult result = new AnalysisResult();

        if (projectRoot == null || !Files.exists(projectRoot)) {
            return result;
        }

        try {
            List<Path> files = new ArrayList<>();
            try (var stream = Files.walk(projectRoot)) {
                stream.filter(Files::isRegularFile).forEach(files::add);
            }

            // 1. Dependency & Manifest Parsing
            parseManifests(files, result);

            // 2. Static Code Analysis (Controllers, Services, Models, Routes)
            Map<ModuleLayer, List<String>> layerFiles = new HashMap<>();
            Map<ModuleLayer, List<String>> layerEvidence = new HashMap<>();

            for (ModuleLayer layer : ModuleLayer.values()) {
                layerFiles.put(layer, new ArrayList<>());
                layerEvidence.put(layer, new ArrayList<>());
            }

            for (Path file : files) {
                String relativePath = projectRoot.relativize(file).toString().replace('\\', '/');
                String fileName = file.getFileName().toString().toLowerCase();

                if (!isSourceFile(fileName)) continue;

                String content = "";
                try {
                    content = Files.readString(file);
                } catch (Exception ignored) {
                    continue;
                }

                categorizeFileAndExtractEvidence(relativePath, fileName, content, layerFiles, layerEvidence, result.detectedTechnologies);
            }

            // 3. Project Module Decomposition & Code Evidence Mapping
            decomposeIntoModules(project, layerFiles, layerEvidence, result);

            // 4. Infer Architecture Type
            if (result.detectedTechnologies.contains("Docker") || result.detectedTechnologies.contains("Kubernetes") || result.detectedTechnologies.contains("Message Broker Integration")) {
                result.architectureType = "Containerized Microservices";
            } else if (result.detectedTechnologies.contains("Spring Boot") && (result.detectedTechnologies.contains("Angular") || result.detectedTechnologies.contains("React"))) {
                result.architectureType = "Decoupled Full-Stack Web Application";
            } else if (result.detectedTechnologies.contains("Express.js") || result.detectedTechnologies.contains("Node.js")) {
                result.architectureType = "Node.js RESTful API Backend";
            } else if (result.detectedTechnologies.contains("FastAPI") || result.detectedTechnologies.contains("Django") || result.detectedTechnologies.contains("Flask")) {
                result.architectureType = "Python Web Architecture";
            } else {
                result.architectureType = "Layered MVC Architecture";
            }

        } catch (IOException e) {
            e.printStackTrace();
        }

        return result;
    }

    private boolean isSourceFile(String fileName) {
        return fileName.endsWith(".java") || fileName.endsWith(".ts") || fileName.endsWith(".js")
                || fileName.endsWith(".py") || fileName.endsWith(".sql") || fileName.endsWith(".html")
                || fileName.endsWith(".jsx") || fileName.endsWith(".tsx");
    }

    private void parseManifests(List<Path> files, AnalysisResult result) {
        for (Path file : files) {
            String name = file.getFileName().toString().toLowerCase();
            try {
                if (name.equals("pom.xml")) {
                    result.detectedTechnologies.add("Java");
                    result.detectedTechnologies.add("Maven");
                    String pomContent = Files.readString(file);
                    if (pomContent.contains("spring-boot")) result.detectedTechnologies.add("Spring Boot");
                    if (pomContent.contains("spring-boot-starter-data-jpa") || pomContent.contains("hibernate")) result.detectedTechnologies.add("Hibernate / JPA");
                    if (pomContent.contains("spring-security")) result.detectedTechnologies.add("Spring Security / JWT Auth");
                    if (pomContent.contains("jsonwebtoken") || pomContent.contains("jjwt")) result.detectedTechnologies.add("JWT Token Management");
                    if (pomContent.contains("feign") || pomContent.contains("openfeign")) result.detectedTechnologies.add("Feign Client / Inter-service HTTP");
                    if (pomContent.contains("amqp") || pomContent.contains("rabbitmq") || pomContent.contains("kafka")) result.detectedTechnologies.add("Message Broker Integration");
                    if (pomContent.contains("mysql")) result.detectedTechnologies.add("MySQL");
                    if (pomContent.contains("h2")) result.detectedTechnologies.add("H2 Database");
                    if (pomContent.contains("postgresql")) result.detectedTechnologies.add("PostgreSQL");
                } else if (name.equals("package.json")) {
                    result.detectedTechnologies.add("Node.js");
                    String pkg = Files.readString(file);
                    if (pkg.contains("@angular")) result.detectedTechnologies.add("Angular");
                    if (pkg.contains("react")) result.detectedTechnologies.add("React");
                    if (pkg.contains("express")) {
                        result.detectedTechnologies.add("Express.js");
                        result.detectedTechnologies.add("RESTful APIs");
                    }
                    if (pkg.contains("jsonwebtoken")) result.detectedTechnologies.add("JWT Authentication");
                    if (pkg.contains("mongoose")) result.detectedTechnologies.add("MongoDB / Mongoose");
                    if (pkg.contains("prisma")) result.detectedTechnologies.add("Prisma ORM");
                    if (pkg.contains("sequelize")) result.detectedTechnologies.add("Sequelize ORM");
                    if (pkg.contains("socket.io")) result.detectedTechnologies.add("WebSocket / Real-time");
                    if (pkg.contains("axios")) result.detectedTechnologies.add("Axios HTTP Client");
                    if (pkg.contains("tailwindcss")) result.detectedTechnologies.add("Tailwind CSS");
                    if (pkg.contains("jest") || pkg.contains("mocha")) result.detectedTechnologies.add("JavaScript Unit Testing");
                } else if (name.equals("requirements.txt") || name.equals("pipfile")) {
                    result.detectedTechnologies.add("Python");
                    String reqs = Files.readString(file).toLowerCase();
                    if (reqs.contains("flask")) { result.detectedTechnologies.add("Flask"); result.detectedTechnologies.add("Microframework"); }
                    if (reqs.contains("django")) { result.detectedTechnologies.add("Django"); result.detectedTechnologies.add("MVC Framework"); }
                    if (reqs.contains("fastapi")) result.detectedTechnologies.add("FastAPI");
                    if (reqs.contains("sqlalchemy")) result.detectedTechnologies.add("SQLAlchemy ORM");
                    if (reqs.contains("pytest")) result.detectedTechnologies.add("Unit Testing (Python)");
                    if (reqs.contains("celery")) result.detectedTechnologies.add("Async Task Queue");
                    if (reqs.contains("torch") || reqs.contains("tensorflow")) result.detectedTechnologies.add("Machine Learning");
                } else if (name.equals("dockerfile") || name.contains("docker-compose")) {
                    result.detectedTechnologies.add("Docker");
                }
            } catch (Exception ignored) {}
        }
    }

    private void categorizeFileAndExtractEvidence(String path, String fileName, String content,
                                                  Map<ModuleLayer, List<String>> layerFiles,
                                                  Map<ModuleLayer, List<String>> layerEvidence,
                                                  Set<String> detectedTech) {
        // Deep Static Analysis: API patterns
        if (content.contains("@GetMapping") || content.contains("@PostMapping") ||
            content.contains("@PutMapping") || content.contains("@DeleteMapping") || content.contains("@PatchMapping")) {
            detectedTech.add("RESTful APIs");
        }
        if (content.contains("@FeignClient")) detectedTech.add("Feign Client / Inter-service HTTP");
        if (content.contains("WebClient") || content.contains("RestTemplate")) detectedTech.add("HTTP Client Calls");
        if (content.contains("KafkaTemplate") || content.contains("RabbitTemplate") || content.contains("@MessageMapping")) {
            detectedTech.add("Message Broker Integration");
        }

        // Deep Static Analysis: Auth patterns
        if (content.contains("SecurityContextHolder") || content.contains("OncePerRequestFilter") ||
            content.contains("@PreAuthorize") || content.contains("UsernamePasswordAuthenticationToken") ||
            content.contains("SecurityFilterChain")) {
            detectedTech.add("Spring Security / JWT Auth");
        }
        if (content.contains("Jwts.parser") || content.contains("JwtUtil") || content.contains("io.jsonwebtoken") || content.contains("jwt.verify")) {
            detectedTech.add("JWT Token Management");
        }

        // Deep Static Analysis: DB Model & ORM patterns
        if (content.contains("@Entity") || content.contains("@Table")) detectedTech.add("JPA Entity Modeling");
        if (content.contains("@OneToMany") || content.contains("@ManyToOne") || content.contains("@ManyToMany")) {
            detectedTech.add("ORM Relationship Mapping");
        }
        if (content.contains("@Query(")) detectedTech.add("JPQL Custom Queries");
        if (fileName.endsWith(".sql")) {
            String sqlUpper = content.toUpperCase();
            if (sqlUpper.contains("SELECT") || sqlUpper.contains("INSERT") || sqlUpper.contains("CREATE TABLE")) {
                detectedTech.add("Raw SQL / Schema Design");
            }
        }

        // Layer Categorization
        // 1. Controllers & API endpoints
        if (content.contains("@RestController") || content.contains("@Controller") || content.contains("@RequestMapping")
                || content.contains("app.get(") || content.contains("router.post(") || content.contains("router.get(")
                || content.contains("@app.route") || content.contains("Blueprint(") || content.contains("APIRouter")
                || fileName.contains("controller") || fileName.equals("routes.py") || fileName.equals("views.py") || fileName.equals("api.py")) {
            layerFiles.get(ModuleLayer.CONTROLLER).add(path);
            detectedTech.add("RESTful APIs");
            String snippet = extractSnippet(content, "@GetMapping", "@PostMapping", "@RequestMapping", "app.get", "router.post", "@RestController", "@app.route", "def get_", "def post_");
            if (snippet != null) layerEvidence.get(ModuleLayer.CONTROLLER).add(snippet);
        }
        // 2. Security & Middleware Filter Chains
        else if (content.contains("SecurityFilterChain") || content.contains("WebSecurityConfigurerAdapter")
                || content.contains("OncePerRequestFilter") || content.contains("JwtAuthFilter") || content.contains("passport")
                || content.contains("jwt.decode") || content.contains("jwt.encode")
                || fileName.contains("security") || fileName.contains("middleware") || (fileName.contains("auth") && (fileName.contains("filter") || fileName.contains("interceptor") || fileName.endsWith(".py")))) {
            layerFiles.get(ModuleLayer.MIDDLEWARE).add(path);
            detectedTech.add("Authentication & Security");
            String snippet = extractSnippet(content, "doFilterInternal", "SecurityFilterChain", "validateToken", "@PreAuthorize", "jwt.decode", "verify_token");
            if (snippet != null) layerEvidence.get(ModuleLayer.MIDDLEWARE).add(snippet);
        }
        // 3. Services / Business logic
        else if (content.contains("@Service") || fileName.contains("service") || fileName.contains("logic") || fileName.contains("nlp")
                || fileName.contains("translate") || fileName.contains("helper") || fileName.contains("manager")
                || (content.contains("class ") && fileName.endsWith(".service.ts"))
                || (fileName.endsWith(".py") && (content.contains("def ") || content.contains("class ")) && !fileName.contains("test"))) {
            layerFiles.get(ModuleLayer.SERVICE).add(path);
            detectedTech.add("Business Logic Layer");
            String snippet = extractSnippet(content, "@Service", "@Transactional", "def ", "class ");
            if (snippet != null) layerEvidence.get(ModuleLayer.SERVICE).add(snippet);
        }
        // 4. Data Access / Repositories
        else if (content.contains("@Repository") || content.contains("JpaRepository") || content.contains("CrudRepository")
                || fileName.contains("repository") || content.contains("mongoose.model") || content.contains("SessionLocal")
                || content.contains("sqlite3.connect") || fileName.equals("db.py") || fileName.equals("database.py")) {
            layerFiles.get(ModuleLayer.REPOSITORY).add(path);
            detectedTech.add("Data Persistence / ORM");
            String snippet = extractSnippet(content, "JpaRepository", "CrudRepository", "@Query", "@Repository", "SessionLocal", "sqlite3.connect");
            if (snippet != null) layerEvidence.get(ModuleLayer.REPOSITORY).add(snippet);
        }
        // 5. Database Models / Entities
        else if (content.contains("@Entity") || content.contains("@Table") || fileName.contains("model") || fileName.contains("entity")
                || fileName.contains("schema") || content.contains("Base = declarative_base()") || content.contains("db.Model")) {
            layerFiles.get(ModuleLayer.DATABASE_MODEL).add(path);
            String snippet = extractSnippet(content, "@Entity", "@Table", "@Id", "class ", "db.Column");
            if (snippet != null) layerEvidence.get(ModuleLayer.DATABASE_MODEL).add(snippet);
        }
        // 6. UI Components
        else if (content.contains("@Component") || (content.contains("export const") && (fileName.endsWith(".jsx") || fileName.endsWith(".tsx")))
                || fileName.endsWith(".component.ts") || fileName.endsWith(".html") || fileName.endsWith(".vue")
                || fileName.endsWith(".jsx") || fileName.endsWith(".tsx") || (fileName.endsWith(".js") && !fileName.contains("server"))) {
            layerFiles.get(ModuleLayer.UI_COMPONENT).add(path);
            String snippet = extractSnippet(content, "@Component", "template", "export class", "function ", "return (");
            if (snippet != null) layerEvidence.get(ModuleLayer.UI_COMPONENT).add(snippet);
        }
        // 7. General / Config
        else if (content.contains("@Configuration") || fileName.contains("config") || fileName.contains("setting")) {
            layerFiles.get(ModuleLayer.CONFIG).add(path);
        }
    }

    private String extractSnippet(String content, String... keywords) {
        String[] lines = content.split("\r?\n");
        for (int i = 0; i < lines.length; i++) {
            for (String kw : keywords) {
                if (lines[i].contains(kw)) {
                    StringBuilder sb = new StringBuilder();
                    int start = Math.max(0, i);
                    int end = Math.min(lines.length, i + 6);
                    for (int j = start; j < end; j++) {
                        sb.append(lines[j]).append("\n");
                    }
                    return sb.toString().trim();
                }
            }
        }
        return null;
    }

    private void decomposeIntoModules(Project project,
                                      Map<ModuleLayer, List<String>> layerFiles,
                                      Map<ModuleLayer, List<String>> layerEvidence,
                                      AnalysisResult result) {
        // 1. API & Controllers Module
        List<String> controllers = layerFiles.get(ModuleLayer.CONTROLLER);
        if (!controllers.isEmpty()) {
            ProjectModule m = new ProjectModule();
            m.setProject(project);

            boolean hasAuth = controllers.stream().anyMatch(f -> f.toLowerCase().contains("auth") || f.toLowerCase().contains("login"));
            m.setName(hasAuth ? "Authentication & REST API Controller Layer" : "REST API & Endpoint Layer");
            m.setModuleLayer(ModuleLayer.CONTROLLER);
            m.setDescription("Handles incoming client requests, routing, parameter validation, and HTTP status codes.");
            m.setKeyFiles(String.join(", ", controllers.subList(0, Math.min(5, controllers.size()))));
            m.setDetectedLanguage("Java/TypeScript");
            if (!layerEvidence.get(ModuleLayer.CONTROLLER).isEmpty()) {
                m.setCodeEvidence(layerEvidence.get(ModuleLayer.CONTROLLER).get(0));
            }
            result.modules.add(m);
        }

        // 2. Business Logic / Services Module
        List<String> services = layerFiles.get(ModuleLayer.SERVICE);
        if (!services.isEmpty()) {
            ProjectModule m = new ProjectModule();
            m.setProject(project);

            boolean isTxn = services.stream().anyMatch(f -> f.toLowerCase().contains("order") || f.toLowerCase().contains("payment") || f.toLowerCase().contains("checkout"));
            boolean isNotif = services.stream().anyMatch(f -> f.toLowerCase().contains("email") || f.toLowerCase().contains("notification") || f.toLowerCase().contains("msg"));
            if (isTxn) {
                m.setName("Business Transaction & Domain Service Layer");
            } else if (isNotif) {
                m.setName("Notification & Messaging Service Layer");
            } else {
                m.setName("Service & Core Domain Logic");
            }

            m.setModuleLayer(ModuleLayer.SERVICE);
            m.setDescription("Encapsulates business operations, transactional boundaries, validation rules, and domain state logic.");
            m.setKeyFiles(String.join(", ", services.subList(0, Math.min(5, services.size()))));
            m.setDetectedLanguage("Java/TypeScript");
            if (!layerEvidence.get(ModuleLayer.SERVICE).isEmpty()) {
                m.setCodeEvidence(layerEvidence.get(ModuleLayer.SERVICE).get(0));
            }
            result.modules.add(m);
        }

        // 3. Data Persistence & ORM Module
        List<String> repos = layerFiles.get(ModuleLayer.REPOSITORY);
        List<String> models = layerFiles.get(ModuleLayer.DATABASE_MODEL);
        if (!repos.isEmpty() || !models.isEmpty()) {
            ProjectModule m = new ProjectModule();
            m.setProject(project);
            m.setName("Data Access & ORM Persistence Layer");
            m.setModuleLayer(ModuleLayer.REPOSITORY);

            List<String> dbFiles = new ArrayList<>();
            dbFiles.addAll(repos);
            dbFiles.addAll(models);
            boolean hasIdentity = dbFiles.stream().anyMatch(f -> f.toLowerCase().contains("user") || f.toLowerCase().contains("account") || f.toLowerCase().contains("profile"));

            m.setDescription("Maps object entities to relational tables and handles database CRUD operations" +
                    (hasIdentity ? " — Handles identity and user persistence." : "."));
            m.setKeyFiles(String.join(", ", dbFiles.subList(0, Math.min(5, dbFiles.size()))));
            m.setDetectedLanguage("JPA / SQL / Hibernate");
            if (!layerEvidence.get(ModuleLayer.REPOSITORY).isEmpty()) {
                m.setCodeEvidence(layerEvidence.get(ModuleLayer.REPOSITORY).get(0));
            } else if (!layerEvidence.get(ModuleLayer.DATABASE_MODEL).isEmpty()) {
                m.setCodeEvidence(layerEvidence.get(ModuleLayer.DATABASE_MODEL).get(0));
            }
            result.modules.add(m);
        }

        // 4. Authentication & Security Middleware
        List<String> security = layerFiles.get(ModuleLayer.MIDDLEWARE);
        if (!security.isEmpty()) {
            ProjectModule m = new ProjectModule();
            m.setProject(project);
            m.setName("Security Filter Chain & Token Middleware");
            m.setModuleLayer(ModuleLayer.MIDDLEWARE);
            m.setDescription("Intercepts incoming HTTP requests, validates JWT tokens, manages security context, and enforces RBAC authorities.");
            m.setKeyFiles(String.join(", ", security.subList(0, Math.min(5, security.size()))));
            m.setDetectedLanguage("Java/Security Filter");
            if (!layerEvidence.get(ModuleLayer.MIDDLEWARE).isEmpty()) {
                m.setCodeEvidence(layerEvidence.get(ModuleLayer.MIDDLEWARE).get(0));
            }
            result.modules.add(m);
        }

        // 5. Frontend Presentation Components
        List<String> ui = layerFiles.get(ModuleLayer.UI_COMPONENT);
        if (!ui.isEmpty()) {
            ProjectModule m = new ProjectModule();
            m.setProject(project);
            m.setName("Client UI & Presentation Components");
            m.setModuleLayer(ModuleLayer.UI_COMPONENT);
            m.setDescription("Renders interactive client user interfaces, forms, and handles reactive front-end state.");
            m.setKeyFiles(String.join(", ", ui.subList(0, Math.min(5, ui.size()))));
            m.setDetectedLanguage("TypeScript / HTML");
            if (!layerEvidence.get(ModuleLayer.UI_COMPONENT).isEmpty()) {
                m.setCodeEvidence(layerEvidence.get(ModuleLayer.UI_COMPONENT).get(0));
            }
            result.modules.add(m);
        }

        // Default module if empty project
        if (result.modules.isEmpty()) {
            ProjectModule m = new ProjectModule();
            m.setProject(project);
            m.setName("Core Application Package");
            m.setModuleLayer(ModuleLayer.GENERAL);
            m.setDescription("Core project files and configuration bootstrap.");
            m.setKeyFiles("Application bootstrap");
            m.setDetectedLanguage("Polyglot");
            result.modules.add(m);
        }
    }
}
