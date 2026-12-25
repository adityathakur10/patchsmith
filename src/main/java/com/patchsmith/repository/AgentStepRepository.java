package com.patchsmith.repository;

import com.patchsmith.entity.AgentStep;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AgentStepRepository extends JpaRepository<AgentStep, Long> {

    Optional<AgentStep> findByRunIdAndStepKey(Long runId, String stepKey);
}
