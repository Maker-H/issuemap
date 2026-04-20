package com.issuemap.infrastructure.persistence;

import com.issuemap.domain.essay.EssayUpdate;
import com.issuemap.domain.essay.EssayUpdateStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EssayUpdateRepository extends JpaRepository<EssayUpdate, Long> {
    List<EssayUpdate> findByEssayBaseSectionIdAndStatusOrderByPublishedAtDesc(
            Long essayBaseSectionId, EssayUpdateStatus status);
}
