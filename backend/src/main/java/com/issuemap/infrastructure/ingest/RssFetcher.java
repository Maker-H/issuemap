package com.issuemap.infrastructure.ingest;

import com.issuemap.domain.source.RawArticle;
import com.issuemap.domain.source.Source;
import com.issuemap.infrastructure.persistence.RawArticleRepository;
import com.issuemap.infrastructure.persistence.SourceRepository;
import com.rometools.rome.feed.synd.SyndEntry;
import com.rometools.rome.feed.synd.SyndFeed;
import com.rometools.rome.io.SyndFeedInput;
import com.rometools.rome.io.XmlReader;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.net.URL;
import java.time.Instant;

@Slf4j
@Component
@RequiredArgsConstructor
public class RssFetcher {

    private final RawArticleRepository articles;
    private final SourceRepository sources;

    @Transactional
    public int fetch(Source source) {
        int added = 0;
        try {
            try (XmlReader reader = new XmlReader(new URL(source.getUrl()))) {
                SyndFeed feed = new SyndFeedInput().build(reader);
                for (SyndEntry e : feed.getEntries()) {
                    String externalId = e.getUri() != null ? e.getUri() : e.getLink();
                    if (externalId == null) continue;
                    if (articles.existsBySourceIdAndExternalId(source.getId(), externalId)) continue;

                    RawArticle row = RawArticle.builder()
                            .sourceId(source.getId())
                            .externalId(externalId)
                            .url(e.getLink() != null ? e.getLink() : externalId)
                            .title(e.getTitle() != null ? e.getTitle() : "(no title)")
                            .author(e.getAuthor())
                            .contentText(e.getDescription() != null ? e.getDescription().getValue() : null)
                            .language(source.getLanguage())
                            .publishedAt(e.getPublishedDate() != null ? e.getPublishedDate().toInstant() : null)
                            .build();
                    articles.save(row);
                    added++;
                }
            }
            source.setLastCrawledAt(Instant.now());
            source.setLastError(null);
        } catch (Exception ex) {
            log.warn("RSS fetch failed source={} err={}", source.getName(), ex.getMessage());
            source.setLastError(ex.getMessage());
        }
        sources.save(source);
        return added;
    }
}
