package com.projectretent.server.controller;

import com.projectretent.server.model.*;
import com.projectretent.server.repository.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final ProjectRepository projectRepository;
    private final SkillGapRepository skillGapRepository;
    private final AssessmentRepository assessmentRepository;
    private final RecoveryPlanRepository planRepository;

    public DashboardController(ProjectRepository projectRepository,
                               SkillGapRepository skillGapRepository,
                               AssessmentRepository assessmentRepository,
                               RecoveryPlanRepository planRepository) {
        this.projectRepository = projectRepository;
        this.skillGapRepository = skillGapRepository;
        this.assessmentRepository = assessmentRepository;
        this.planRepository = planRepository;
    }

    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getDashboardStats() {
        List<Project> projects = projectRepository.findAll();
        List<SkillGap> gaps = skillGapRepository.findAll();
        List<Assessment> assessments = assessmentRepository.findAll();

        long totalProjects = projects.size();
        long totalGaps = gaps.size();
        long verifiedRecovered = gaps.stream().filter(g -> Boolean.TRUE.equals(g.getVerifiedRecovered())).count();

        double avgRetention = gaps.isEmpty() ? 85.0 :
                gaps.stream().mapToDouble(SkillGap::getRetentionScore).average().orElse(85.0);

        // Placement readiness calculation:
        // Weighted formula: 40% projects present, 30% retention index, 30% verified recovered ratio
        double recoveredRatio = totalGaps > 0 ? ((double) verifiedRecovered / totalGaps) * 100.0 : 50.0;
        double readinessIndex = (Math.min(100.0, totalProjects * 25.0) * 0.4)
                + (avgRetention * 0.3)
                + (recoveredRatio * 0.3);
        readinessIndex = Math.min(98.0, Math.max(30.0, readinessIndex));

        // Group skills by category
        Map<String, List<Map<String, Object>>> categoryMap = new LinkedHashMap<>();
        for (SkillGap g : gaps) {
            Skill s = g.getSkill();
            String cat = s.getCategory() != null ? s.getCategory() : "General";
            categoryMap.putIfAbsent(cat, new ArrayList<>());
            Map<String, Object> item = new HashMap<>();
            item.put("skillName", s.getName());
            item.put("retentionScore", g.getRetentionScore());
            item.put("severity", g.getGapSeverity());
            item.put("verified", g.getVerifiedRecovered());
            categoryMap.get(cat).add(item);
        }

        Map<String, Object> stats = new HashMap<>();
        stats.put("totalProjects", totalProjects);
        stats.put("totalSkillsMapped", totalGaps);
        stats.put("verifiedRecovered", verifiedRecovered);
        stats.put("averageRetention", Math.round(avgRetention * 10.0) / 10.0);
        stats.put("placementReadinessIndex", Math.round(readinessIndex));
        stats.put("skillsByCategory", categoryMap);
        stats.put("recentAssessments", assessments);
        stats.put("recentProjects", projects);

        return ResponseEntity.ok(stats);
    }
}
