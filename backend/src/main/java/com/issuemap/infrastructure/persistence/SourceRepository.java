package com.issuemap.infrastructure.persistence;

import com.issuemap.domain.source.Source;
import com.issuemap.domain.source.SourceType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SourceRepository extends JpaRepository<Source, Long> {
    List<Source> findByIsActiveTrue();
    List<Source> findByTypeAndIsActiveTrue(SourceType type);
}
