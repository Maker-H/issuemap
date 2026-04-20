package com.issuemap.infrastructure.persistence;

import com.issuemap.domain.essay.EssayBaseSection;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EssayBaseSectionRepository extends JpaRepository<EssayBaseSection, Long> {
    List<EssayBaseSection> findByEssayBaseIdOrderByOrderIndexAsc(Long essayBaseId);
}
