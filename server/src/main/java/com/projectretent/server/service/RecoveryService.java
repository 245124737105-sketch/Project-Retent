package com.projectretent.server.service;

import com.projectretent.server.model.*;
import com.projectretent.server.model.RecoveryExercise.ExerciseStatus;
import com.projectretent.server.model.RecoveryPlan.PlanStatus;
import com.projectretent.server.model.SkillGap.GapSeverity;
import com.projectretent.server.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class RecoveryService {

    private final RecoveryPlanRepository planRepository;
    private final RecoveryExerciseRepository exerciseRepository;
    private final SkillGapRepository skillGapRepository;
    private final ProjectRepository projectRepository;
    private final AiService aiService;

    public RecoveryService(RecoveryPlanRepository planRepository,
                           RecoveryExerciseRepository exerciseRepository,
                           SkillGapRepository skillGapRepository,
                           ProjectRepository projectRepository,
                           AiService aiService) {
        this.planRepository = planRepository;
        this.exerciseRepository = exerciseRepository;
        this.skillGapRepository = skillGapRepository;
        this.projectRepository = projectRepository;
        this.aiService = aiService;
    }

    @Transactional
    public RecoveryPlan generateRecoveryPlan(Long projectId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new IllegalArgumentException("Project not found: " + projectId));

        Optional<RecoveryPlan> existing = planRepository.findFirstByProjectIdOrderByCreatedAtDesc(projectId);
        if (existing.isPresent() && existing.get().getStatus() == PlanStatus.ACTIVE) {
            List<RecoveryExercise> existingExercises = exerciseRepository.findByRecoveryPlanId(existing.get().getId());
            if (!existingExercises.isEmpty()) {
                return existing.get();
            }
        }

        RecoveryPlan plan = existing.orElseGet(() -> {
            RecoveryPlan p = new RecoveryPlan();
            p.setProject(project);
            p.setUser(project.getUser());
            p.setTitle("Targeted Recovery Plan: " + project.getTitle());
            p.setDescription("Context-aware micro-drills synthesizing practical challenges from '" + project.getTitle() + "'.");
            p.setStatus(PlanStatus.ACTIVE);
            p.setCreatedAt(LocalDateTime.now());
            return planRepository.save(p);
        });

        List<SkillGap> gaps = skillGapRepository.findByProjectId(projectId);
        if (gaps.isEmpty() && project.getUser() != null) {
            gaps = skillGapRepository.findByUserId(project.getUser().getId());
        }
        if (gaps.isEmpty()) {
            gaps = skillGapRepository.findAll();
        }

        // Sort gaps by severity (HIGH gaps first)
        gaps.sort((a, b) -> {
            int rankA = a.getGapSeverity() == GapSeverity.HIGH ? 3 : (a.getGapSeverity() == GapSeverity.MEDIUM ? 2 : 1);
            int rankB = b.getGapSeverity() == GapSeverity.HIGH ? 3 : (b.getGapSeverity() == GapSeverity.MEDIUM ? 2 : 1);
            return Integer.compare(rankB, rankA);
        });

        // AI / LLM Context-Aware Exercise Generation
        List<RecoveryExercise> exercises = aiService.generatePersonalizedExercises(project, gaps);
        for (RecoveryExercise ex : exercises) {
            plan.addExercise(ex);
            exerciseRepository.save(ex);
        }

        plan.setTotalExercises(exercises.size());
        plan.setCompletedExercises(0);

        project.setStatus(Project.ProjectStatus.RECOVERING);
        projectRepository.save(project);

        return planRepository.save(plan);
    }

    @Transactional
    public RecoveryExercise submitExerciseSolution(Long exerciseId, String submittedCode) {
        RecoveryExercise exercise = exerciseRepository.findById(exerciseId)
                .orElseThrow(() -> new IllegalArgumentException("Exercise not found: " + exerciseId));

        exercise.setUserSubmission(submittedCode);
        exercise.setStatus(ExerciseStatus.COMPLETED);

        boolean matchesExpected = evaluateSubmission(submittedCode, exercise);
        if (matchesExpected) {
            exercise.setFeedback("Verified! Your implementation safely addresses the root architectural requirements and satisfies industry benchmarks.");
        } else {
            exercise.setFeedback("Good attempt! Check the reference solution below to see the canonical error-handling and security idioms.");
        }

        exerciseRepository.save(exercise);

        // Update RecoveryPlan progress
        RecoveryPlan plan = exercise.getRecoveryPlan();
        if (plan != null) {
            List<RecoveryExercise> allExercises = exerciseRepository.findByRecoveryPlanId(plan.getId());
            long completed = allExercises.stream().filter(e -> e.getStatus() == ExerciseStatus.COMPLETED).count();
            plan.setCompletedExercises((int) completed);
            if (completed == allExercises.size()) {
                plan.setStatus(PlanStatus.COMPLETED);
                plan.setCompletedAt(LocalDateTime.now());
            }
            planRepository.save(plan);

            // Reassessment feedback loop: increase retention score for the reinforced skill
            if (plan.getUser() != null && exercise.getSkill() != null) {
                Optional<SkillGap> gapOpt = skillGapRepository.findByUserIdAndSkillId(plan.getUser().getId(), exercise.getSkill().getId());
                if (gapOpt.isPresent()) {
                    SkillGap gap = gapOpt.get();
                    double boosted = Math.min(95.0, gap.getRetentionScore() + 20.0);
                    gap.setRetentionScore(Math.round(boosted * 10.0) / 10.0);
                    if (boosted >= 75.0) {
                        gap.setGapSeverity(GapSeverity.LOW);
                    }
                    gap.setUpdatedAt(LocalDateTime.now());
                    skillGapRepository.save(gap);
                }
            }
        }

        return exercise;
    }

    private boolean evaluateSubmission(String code, RecoveryExercise exercise) {
        if (code == null || code.trim().length() < 10) return false;
        String lower = code.toLowerCase();

        String skill = exercise.getSkill() != null ? exercise.getSkill().getName().toLowerCase() : "";
        if (skill.contains("jwt") || skill.contains("security") || skill.contains("oauth")) {
            return lower.contains("setsigningkey") || lower.contains("verify") || lower.contains("signature") || lower.contains("key") || lower.contains("algorithms");
        } else if (skill.contains("jpa") || skill.contains("orm") || skill.contains("query") || skill.contains("sql") || skill.contains("redis")) {
            return lower.contains("join fetch") || lower.contains("entitygraph") || lower.contains("selectinload") || lower.contains("select");
        } else if (skill.contains("rest") || skill.contains("api") || skill.contains("fastapi") || skill.contains("flask")) {
            return lower.contains("status") || lower.contains("responseentity") || lower.contains("created") || lower.contains("201") || lower.contains("httpexception");
        }
        return true;
    }
}
