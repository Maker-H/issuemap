package com.issuemap.web.public_.dto;

import java.time.Instant;
import java.util.List;

public record IssueDetailDto(
        Long id,
        String slug,
        String title,
        String description,
        List<AxisDto> axes,
        EssayBaseDto essayBase,
        Instant lastUpdatedAt
) {
    public record AxisDto(Long id, String name, String description, Integer orderIndex) {}

    public record EssayBaseDto(
            Long id,
            Integer version,
            Instant publishedAt,
            String introMarkdown,
            List<SectionDto> sections
    ) {}

    public record SectionDto(
            Long id,
            Long axisId,
            String bodyMarkdown,
            List<CitationDto> citations,
            List<UpdateDto> updates
    ) {}

    public record UpdateDto(
            Long id,
            String summary,
            String bodyMarkdown,
            Instant eventAt,
            Instant publishedAt,
            List<CitationDto> citations
    ) {}

    public record CitationDto(
            Long rawArticleId,
            String quote,
            String footnoteKey,
            String sourceName,
            String url
    ) {}
}
