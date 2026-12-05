package com.projectretent.server.repository;

import com.projectretent.server.model.RecoveryPlan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RecoveryPlanRepository extends JpaRepository<RecoveryPlan, Long> {
    List<RecoveryPlan> findByUserIdOrderByCreatedAtDesc(Long userId);
    Optional<RecoveryPlan> findFirstByProjectIdOrderByCreatedAtDesc(Long projectId);
}
