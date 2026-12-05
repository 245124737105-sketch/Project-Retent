package com.projectretent.server.controller;

import com.projectretent.server.model.Assessment;
import com.projectretent.server.model.AssessmentQuestion;
import com.projectretent.server.repository.AssessmentQuestionRepository;
import com.projectretent.server.repository.AssessmentRepository;
import com.projectretent.server.service.AssessmentService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/assessments")
public class AssessmentController {

    private final AssessmentService assessmentService;
    private final AssessmentRepository assessmentRepository;
    private final AssessmentQuestionRepository questionRepository;

    public AssessmentController(AssessmentService assessmentService,
                                AssessmentRepository assessmentRepository,
                                AssessmentQuestionRepository questionRepository) {
        this.assessmentService = assessmentService;
        this.assessmentRepository = assessmentRepository;
        this.questionRepository = questionRepository;
    }

    @PostMapping("/diagnostic/{projectId}")
    public ResponseEntity<Assessment> startDiagnostic(@PathVariable Long projectId) {
        Assessment assessment = assessmentService.createDiagnosticAssessment(projectId);
        return ResponseEntity.ok(assessment);
    }

    @PostMapping("/reassessment/{projectId}")
    public ResponseEntity<Assessment> startReassessment(@PathVariable Long projectId) {
        Assessment assessment = assessmentService.createReassessment(projectId);
        return ResponseEntity.ok(assessment);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getAssessment(@PathVariable Long id) {
        return assessmentRepository.findById(id).map(assessment -> {
            List<AssessmentQuestion> questions = questionRepository.findByAssessmentId(id);
            Map<String, Object> resp = new HashMap<>();
            resp.put("assessment", assessment);
            resp.put("questions", questions);
            return ResponseEntity.ok(resp);
        }).orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{id}/submit")
    public ResponseEntity<Assessment> submitAssessment(
            @PathVariable Long id,
            @RequestBody Map<Long, Integer> answers
    ) {
        Assessment result = assessmentService.submitAssessment(id, answers);
        return ResponseEntity.ok(result);
    }
}
