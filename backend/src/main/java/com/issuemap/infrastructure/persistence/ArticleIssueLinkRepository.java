package com.issuemap.infrastructure.persistence;

import com.issuemap.domain.source.ArticleIssueLink;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface ArticleIssueLinkRepository extends JpaRepository<ArticleIssueLink, Long> {

    @Query("""
           SELECT l FROM ArticleIssueLink l
           WHERE l.issueId = :issueId
             AND l.classifiedAt > :since
           ORDER BY l.classifiedAt DESC
           """)
    List<ArticleIssueLink> findRecentByIssue(@Param("issueId") Long issueId,
                                             @Param("since") Instant since);

    long countByIssueId(Long issueId);
}
