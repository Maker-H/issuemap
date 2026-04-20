package com.issuemap.infrastructure.persistence;

import com.issuemap.domain.source.RawArticle;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface RawArticleRepository extends JpaRepository<RawArticle, Long> {
    Optional<RawArticle> findBySourceIdAndExternalId(Long sourceId, String externalId);
    boolean existsBySourceIdAndExternalId(Long sourceId, String externalId);

    @Query("SELECT a FROM RawArticle a ORDER BY COALESCE(a.publishedAt, a.fetchedAt) DESC")
    List<RawArticle> findRecent(Pageable pageable);
}
