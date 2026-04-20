package com.issuemap.infrastructure.persistence;

import com.issuemap.domain.essay.Citation;
import com.issuemap.domain.essay.CitationOwnerType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CitationRepository extends JpaRepository<Citation, Long> {
    List<Citation> findByOwnerTypeAndOwnerId(CitationOwnerType ownerType, Long ownerId);
}
