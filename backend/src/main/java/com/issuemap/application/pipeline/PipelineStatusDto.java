package com.issuemap.application.pipeline;

import java.util.Map;

/**
 * 이슈 파이프라인 현황 스냅샷.
 * currentStage: "AXIS_PROPOSAL" → "AXIS_FINALIZE" → "CLASSIFICATION" → "ESSAY_BASE" → "REVIEW" → "LIVE"
 */
public record PipelineStatusDto(
        Map<String, Object> sources,
        Map<String, Object> articles,
        Map<String, Object> axes,
        Map<String, Object> essayBase,
        Map<String, Object> review,
        String currentStage
) {}
