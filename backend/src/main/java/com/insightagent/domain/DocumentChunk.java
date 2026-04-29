package com.insightagent.domain;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record DocumentChunk(
        UUID id,
        UUID documentId,
        UUID knowledgeBaseId,
        String content,
        int chunkIndex,
        int tokenEstimate,
        Map<String, Object> metadata,
        float[] embedding,
        Instant createdAt
) {
}

