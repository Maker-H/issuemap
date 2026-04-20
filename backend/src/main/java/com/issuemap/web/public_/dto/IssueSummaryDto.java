package com.issuemap.web.public_.dto;

import java.time.Instant;

public record IssueSummaryDto(
        Long id,
        String slug,
        String title,
        String description,
        Instant updatedAt
) {}
