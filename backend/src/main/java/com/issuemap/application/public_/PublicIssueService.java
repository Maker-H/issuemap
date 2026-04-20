package com.issuemap.application.public_;

import com.issuemap.domain.essay.*;
import com.issuemap.domain.issue.Axis;
import com.issuemap.domain.issue.Issue;
import com.issuemap.domain.issue.IssueStatus;
import com.issuemap.domain.source.RawArticle;
import com.issuemap.domain.source.Source;
import com.issuemap.infrastructure.persistence.*;
import com.issuemap.web.public_.dto.IssueDetailDto;
import com.issuemap.web.public_.dto.IssueSummaryDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PublicIssueService {

    private final IssueRepository issues;
    private final AxisRepository axes;
    private final EssayBaseRepository essayBases;
    private final EssayBaseSectionRepository sections;
    private final EssayUpdateRepository updates;
    private final CitationRepository citations;
    private final RawArticleRepository articles;
    private final SourceRepository sources;

    public List<IssueSummaryDto> listActive() {
        return issues.findByStatusOrderByUpdatedAtDesc(IssueStatus.ACTIVE).stream()
                .map(i -> new IssueSummaryDto(i.getId(), i.getSlug(), i.getTitle(),
                        i.getDescription(), i.getUpdatedAt()))
                .toList();
    }

    public Optional<IssueDetailDto> findBySlug(String slug) {
        Issue issue = issues.findBySlug(slug).orElse(null);
        if (issue == null) return Optional.empty();

        List<Axis> axisList = axes.findByIssueIdOrderByOrderIndexAsc(issue.getId());

        EssayBase base = essayBases
                .findFirstByIssueIdAndStatusOrderByVersionDesc(issue.getId(), EssayBaseStatus.PUBLISHED)
                .orElse(null);

        IssueDetailDto.EssayBaseDto essayDto = null;
        Instant lastUpdated = issue.getUpdatedAt();

        if (base != null) {
            List<EssayBaseSection> secs = sections.findByEssayBaseIdOrderByOrderIndexAsc(base.getId());
            List<IssueDetailDto.SectionDto> sectionDtos = new ArrayList<>(secs.size());

            for (EssayBaseSection sec : secs) {
                List<EssayUpdate> pubUpdates = updates
                        .findByEssayBaseSectionIdAndStatusOrderByPublishedAtDesc(sec.getId(), EssayUpdateStatus.PUBLISHED);

                List<IssueDetailDto.UpdateDto> updateDtos = new ArrayList<>(pubUpdates.size());
                for (EssayUpdate u : pubUpdates) {
                    List<IssueDetailDto.CitationDto> cits = buildCitationDtos(
                            citations.findByOwnerTypeAndOwnerId(CitationOwnerType.ESSAY_UPDATE, u.getId()));
                    if (u.getPublishedAt() != null && u.getPublishedAt().isAfter(lastUpdated)) {
                        lastUpdated = u.getPublishedAt();
                    }
                    updateDtos.add(new IssueDetailDto.UpdateDto(
                            u.getId(), u.getSummaryText(), u.getBodyMarkdown(),
                            u.getEventAt(), u.getPublishedAt(), cits
                    ));
                }

                List<IssueDetailDto.CitationDto> secCits = buildCitationDtos(
                        citations.findByOwnerTypeAndOwnerId(CitationOwnerType.ESSAY_BASE_SECTION, sec.getId()));

                sectionDtos.add(new IssueDetailDto.SectionDto(
                        sec.getId(), sec.getAxisId(), sec.getBodyMarkdown(), secCits, updateDtos));
            }

            essayDto = new IssueDetailDto.EssayBaseDto(
                    base.getId(), base.getVersion(), base.getPublishedAt(),
                    base.getIntroMarkdown(), sectionDtos);
        }

        List<IssueDetailDto.AxisDto> axisDtos = axisList.stream()
                .map(a -> new IssueDetailDto.AxisDto(a.getId(), a.getName(), a.getDescription(), a.getOrderIndex()))
                .toList();

        return Optional.of(new IssueDetailDto(
                issue.getId(), issue.getSlug(), issue.getTitle(), issue.getDescription(),
                axisDtos, essayDto, lastUpdated
        ));
    }

    private List<IssueDetailDto.CitationDto> buildCitationDtos(List<Citation> raw) {
        if (raw.isEmpty()) return List.of();
        Map<Long, RawArticle> articleMap = articles.findAllById(
                raw.stream().map(Citation::getRawArticleId).toList()
        ).stream().collect(Collectors.toMap(RawArticle::getId, a -> a));
        Map<Long, Source> sourceMap = sources.findAllById(
                articleMap.values().stream().map(RawArticle::getSourceId).distinct().toList()
        ).stream().collect(Collectors.toMap(Source::getId, s -> s));

        return raw.stream().map(c -> {
            RawArticle a = articleMap.get(c.getRawArticleId());
            Source s = a != null ? sourceMap.get(a.getSourceId()) : null;
            return new IssueDetailDto.CitationDto(
                    c.getRawArticleId(),
                    c.getQuoteText(),
                    c.getFootnoteKey(),
                    s != null ? s.getName() : null,
                    a != null ? a.getUrl() : null
            );
        }).toList();
    }
}
