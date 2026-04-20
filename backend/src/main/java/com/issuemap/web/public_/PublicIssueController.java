package com.issuemap.web.public_;

import com.issuemap.application.public_.PublicIssueService;
import com.issuemap.web.public_.dto.IssueDetailDto;
import com.issuemap.web.public_.dto.IssueSummaryDto;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/issues")
@RequiredArgsConstructor
public class PublicIssueController {

    private final PublicIssueService service;

    @GetMapping
    public List<IssueSummaryDto> list() {
        return service.listActive();
    }

    @GetMapping("/{slug}")
    public ResponseEntity<IssueDetailDto> detail(@PathVariable String slug) {
        return service.findBySlug(slug)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}
