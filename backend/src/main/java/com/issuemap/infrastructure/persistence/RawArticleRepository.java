package com.issuemap.infrastructure.persistence;

import com.issuemap.domain.source.RawArticle;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RawArticleRepository extends JpaRepository<RawArticle, Long> {
    Optional<RawArticle> findBySourceIdAndExternalId(Long sourceId, String externalId);
    boolean existsBySourceIdAndExternalId(Long sourceId, String externalId);
}
