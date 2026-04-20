package com.issuemap.web.admin.dto;

import jakarta.validation.constraints.NotBlank;

public record AxisRequest(
        @NotBlank String name,
        String description,
        Integer orderIndex
) {}
