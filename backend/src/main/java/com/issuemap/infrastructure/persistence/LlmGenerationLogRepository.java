package com.issuemap.infrastructure.persistence;

import com.issuemap.domain.llm.LlmGenerationLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LlmGenerationLogRepository extends JpaRepository<LlmGenerationLog, Long> {
}
