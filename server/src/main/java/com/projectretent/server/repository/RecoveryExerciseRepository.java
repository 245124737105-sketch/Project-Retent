package com.projectretent.server.repository;

import com.projectretent.server.model.RecoveryExercise;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RecoveryExerciseRepository extends JpaRepository<RecoveryExercise, Long> {
    List<RecoveryExercise> findByRecoveryPlanId(Long recoveryPlanId);
}
