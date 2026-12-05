package com.projectretent.server.controller;

import com.projectretent.server.model.RecoveryExercise;
import com.projectretent.server.model.RecoveryPlan;
import com.projectretent.server.repository.RecoveryExerciseRepository;
import com.projectretent.server.repository.RecoveryPlanRepository;
import com.projectretent.server.service.RecoveryService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/recovery")
public class RecoveryController {

    private final RecoveryService recoveryService;
    private final RecoveryPlanRepository planRepository;
    private final RecoveryExerciseRepository exerciseRepository;

    public RecoveryController(RecoveryService recoveryService,
                              RecoveryPlanRepository planRepository,
                              RecoveryExerciseRepository exerciseRepository) {
        this.recoveryService = recoveryService;
        this.planRepository = planRepository;
        this.exerciseRepository = exerciseRepository;
    }

    @PostMapping("/generate/{projectId}")
    public ResponseEntity<RecoveryPlan> generatePlan(@PathVariable Long projectId) {
        RecoveryPlan plan = recoveryService.generateRecoveryPlan(projectId);
        return ResponseEntity.ok(plan);
    }

    @GetMapping("/plan/{projectId}")
    public ResponseEntity<Map<String, Object>> getPlan(@PathVariable Long projectId) {
        return planRepository.findFirstByProjectIdOrderByCreatedAtDesc(projectId)
                .map(plan -> {
                    List<RecoveryExercise> exercises = exerciseRepository.findByRecoveryPlanId(plan.getId());
                    if (exercises.isEmpty()) {
                        RecoveryPlan populated = recoveryService.generateRecoveryPlan(projectId);
                        exercises = exerciseRepository.findByRecoveryPlanId(populated.getId());
                        plan = populated;
                    }
                    Map<String, Object> map = new HashMap<>();
                    map.put("plan", plan);
                    map.put("exercises", exercises);
                    return ResponseEntity.ok(map);
                }).orElseGet(() -> {
                    RecoveryPlan generated = recoveryService.generateRecoveryPlan(projectId);
                    List<RecoveryExercise> exercises = exerciseRepository.findByRecoveryPlanId(generated.getId());
                    Map<String, Object> map = new HashMap<>();
                    map.put("plan", generated);
                    map.put("exercises", exercises);
                    return ResponseEntity.ok(map);
                });
    }

    @PostMapping("/exercise/{exerciseId}/submit")
    public ResponseEntity<RecoveryExercise> submitSolution(
            @PathVariable Long exerciseId,
            @RequestBody Map<String, String> payload
    ) {
        String code = payload.getOrDefault("code", "");
        RecoveryExercise exercise = recoveryService.submitExerciseSolution(exerciseId, code);
        return ResponseEntity.ok(exercise);
    }
}
