package com.projectretent.server.repository;

import com.projectretent.server.model.SkillGap;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SkillGapRepository extends JpaRepository<SkillGap, Long> {
    List<SkillGap> findByUserId(Long userId);
    List<SkillGap> findByProjectId(Long projectId);
    Optional<SkillGap> findByUserIdAndSkillId(Long userId, Long skillId);
}
