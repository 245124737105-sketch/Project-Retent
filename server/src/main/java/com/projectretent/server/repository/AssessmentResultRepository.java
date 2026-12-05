package com.projectretent.server.repository;

import com.projectretent.server.model.AssessmentResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AssessmentResultRepository extends JpaRepository<AssessmentResult, Long> {
    List<AssessmentResult> findByAssessmentId(Long assessmentId);
    List<AssessmentResult> findByUserId(Long userId);
    List<AssessmentResult> findByProjectId(Long projectId);
}
