package com.issuemap.infrastructure.persistence;

import com.issuemap.domain.issue.Issue;
import com.issuemap.domain.issue.IssueStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface IssueRepository extends JpaRepository<Issue, Long> {
    Optional<Issue> findBySlug(String slug);
    List<Issue> findByStatusOrderByUpdatedAtDesc(IssueStatus status);
}
