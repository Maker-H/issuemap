package com.issuemap.application.ingestion;

import com.issuemap.domain.source.Source;
import com.issuemap.domain.source.SourceType;
import com.issuemap.infrastructure.ingest.RssFetcher;
import com.issuemap.infrastructure.persistence.SourceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@ConditionalOnProperty(prefix = "ingestion.rss", name = "enabled", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
public class IngestionScheduler {

    private final SourceRepository sources;
    private final RssFetcher rssFetcher;

    /** RSS sweep. Fixed-delay in ms; set via ingestion.rss.fixed-delay-seconds. */
    @Scheduled(fixedDelayString = "${ingestion.rss.fixed-delay-seconds:900}000")
    public void sweepRss() {
        List<Source> rssSources = sources.findByTypeAndIsActiveTrue(SourceType.RSS);
        int total = 0;
        for (Source s : rssSources) {
            try {
                total += rssFetcher.fetch(s);
            } catch (Exception e) {
                log.warn("fetch failed source={} err={}", s.getName(), e.getMessage());
            }
        }
        if (total > 0) log.info("RSS sweep: {} new articles across {} sources", total, rssSources.size());
    }
}
