package com.issuemap.web.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record IssueRequest(
        @NotBlank @Pattern(regexp = "^[a-z0-9-]+$", message = "slug must be lowercase, digits, or hyphen")
        String slug,
        @NotBlank String title,
        String description
) {}
