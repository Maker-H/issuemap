package com.issuemap.web.admin;

import com.issuemap.domain.source.Source;
import com.issuemap.domain.source.SourceType;
import com.issuemap.infrastructure.persistence.SourceRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/sources")
@RequiredArgsConstructor
public class AdminSourceController {

    private final SourceRepository sources;

    public record SourceRequest(
            @NotNull SourceType type,
            @NotBlank String name,
            @NotBlank String url,
            String externalRef,
            String credibilityTier,
            String language,
            Boolean isActive
    ) {}

    @GetMapping
    public List<Source> list() { return sources.findAll(); }

    @PostMapping
    @Transactional
    public Source create(@Valid @RequestBody SourceRequest req) {
        return sources.save(Source.builder()
                .type(req.type())
                .name(req.name())
                .url(req.url())
                .externalRef(req.externalRef())
                .credibilityTier(req.credibilityTier() == null ? "B" : req.credibilityTier())
                .language(req.language() == null ? "ko" : req.language())
                .isActive(req.isActive() == null ? true : req.isActive())
                .build());
    }

    @PatchMapping("/{id}")
    @Transactional
    public ResponseEntity<Source> update(@PathVariable Long id, @Valid @RequestBody SourceRequest req) {
        return sources.findById(id).map(s -> {
            s.setType(req.type());
            s.setName(req.name());
            s.setUrl(req.url());
            s.setExternalRef(req.externalRef());
            if (req.credibilityTier() != null) s.setCredibilityTier(req.credibilityTier());
            if (req.language() != null) s.setLanguage(req.language());
            if (req.isActive() != null) s.setIsActive(req.isActive());
            return ResponseEntity.ok(sources.save(s));
        }).orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (!sources.existsById(id)) return ResponseEntity.notFound().build();
        sources.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
