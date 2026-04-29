package com.insightagent.domain;

import java.util.Map;
import java.util.UUID;

public record RetrievedChunk(
        UUID id,
        UUID documentId,
        UUID knowledgeBaseId,
        String content,
        int chunkIndex,
        int tokenEstimate,
        Map<String, Object> metadata,
        double score,
        int citationIndex
) {
}

