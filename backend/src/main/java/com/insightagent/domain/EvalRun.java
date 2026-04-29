package com.insightagent.domain;

import java.time.Instant;
import java.util.UUID;

public record EvalRun(
        UUID id,
        UUID knowledgeBaseId,
        UUID startedBy,
        Instant startedAt,
        Instant finishedAt,
        Double citationRate,
        Double keywordHitRate,
        Double avgLatencyMs
) {
}

