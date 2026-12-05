package com.projectretent.server.controller;

import com.projectretent.server.model.*;
import com.projectretent.server.repository.*;
import com.projectretent.server.service.CodeAnalysisService;
import com.projectretent.server.service.FileStorageService;
import com.projectretent.server.service.SkillMappingService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/api/projects")
public class ProjectController {

    private final ProjectRepository projectRepository;
    private final ProjectModuleRepository moduleRepository;
    private final SkillGapRepository skillGapRepository;
    private final UserRepository userRepository;
    private final FileStorageService fileStorageService;
    private final CodeAnalysisService codeAnalysisService;
    private final SkillMappingService skillMappingService;

    public ProjectController(ProjectRepository projectRepository,
                             ProjectModuleRepository moduleRepository,
                             SkillGapRepository skillGapRepository,
                             UserRepository userRepository,
                             FileStorageService fileStorageService,
                             CodeAnalysisService codeAnalysisService,
                             SkillMappingService skillMappingService) {
        this.projectRepository = projectRepository;
        this.moduleRepository = moduleRepository;
        this.skillGapRepository = skillGapRepository;
        this.userRepository = userRepository;
        this.fileStorageService = fileStorageService;
        this.codeAnalysisService = codeAnalysisService;
        this.skillMappingService = skillMappingService;
    }

    @GetMapping
    public ResponseEntity<List<Project>> listProjects() {
        return ResponseEntity.ok(projectRepository.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Project> getProject(@PathVariable Long id) {
        return projectRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{id}/modules")
    public ResponseEntity<List<ProjectModule>> getModules(@PathVariable Long id) {
        return ResponseEntity.ok(moduleRepository.findByProjectId(id));
    }

    @GetMapping("/{id}/gaps")
    public ResponseEntity<List<SkillGap>> getSkillGaps(@PathVariable Long id) {
        List<SkillGap> gaps = skillGapRepository.findByProjectId(id);
        if (gaps.isEmpty()) {
            projectRepository.findById(id).ifPresent(p -> {
                if (p.getUser() != null) {
                    gaps.addAll(skillGapRepository.findByUserId(p.getUser().getId()));
                }
            });
        }
        return ResponseEntity.ok(gaps);
    }

    @PostMapping("/upload")
    public ResponseEntity<?> uploadProject(
            @RequestParam("file") MultipartFile file,
            @RequestParam("title") String title,
            @RequestParam(value = "description", required = false) String description,
            @RequestParam(value = "completionDate", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate completionDate,
            @RequestParam(value = "repoUrl", required = false) String repoUrl
    ) {
        try {
            User user = userRepository.findAll().stream().findFirst().orElse(null);

            Project project = new Project();
            project.setUser(user);
            project.setTitle(title);
            project.setDescription(description != null ? description : "Academic hands-on project upload");
            project.setOriginalFilename(file.getOriginalFilename());
            project.setCompletionDate(completionDate != null ? completionDate : LocalDate.now().minusMonths(6));
            project.setRepoUrl(repoUrl);
            project = projectRepository.save(project);

            // 1. Extract ZIP securely
            Path projectDir = fileStorageService.storeAndExtractZip(file, project.getId());
            project.setStoragePath(projectDir.toString());

            // 2. Static Code Analysis & Module Decomposition
            CodeAnalysisService.AnalysisResult analysis = codeAnalysisService.analyzeProject(projectDir, project);
            project.setDetectedTechnologies(String.join(", ", analysis.detectedTechnologies));
            project.setArchitectureType(analysis.architectureType);
            project.setStatus(Project.ProjectStatus.PARSED);

            for (ProjectModule module : analysis.modules) {
                project.addModule(module);
            }
            project = projectRepository.save(project);

            // 3. Skill Mapping & Decay Estimation
            skillMappingService.mapSkillsAndEstimateGaps(project, analysis.modules);

            Map<String, Object> response = new HashMap<>();
            response.put("message", "Project uploaded, extracted, and analyzed successfully!");
            response.put("projectId", project.getId());
            response.put("title", project.getTitle());
            response.put("detectedTechnologies", project.getDetectedTechnologies());
            response.put("architectureType", project.getArchitectureType());
            response.put("moduleCount", analysis.modules.size());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}
