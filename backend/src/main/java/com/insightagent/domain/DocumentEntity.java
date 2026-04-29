package com.insightagent.domain;

import java.time.Instant;
import java.util.UUID;

public record DocumentEntity(
        UUID id,
        UUID knowledgeBaseId,
        String filename,
        String contentType,
        long fileSize,
        UUID uploadedBy,
        DocumentStatus status,
        String errorMessage,
        String extractedText,
        Instant createdAt,
        Instant updatedAt
) {
}

