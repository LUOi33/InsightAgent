package com.insightagent.domain;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public record EvalSampleResult(
        UUID id,
        UUID runId,
        UUID datasetId,
        String question,
        String answer,
        List<Map<String, Object>> retrievedChunks,
        boolean hasCitation,
        Map<String, Object> keywordHits,
        long latencyMs
) {
}

