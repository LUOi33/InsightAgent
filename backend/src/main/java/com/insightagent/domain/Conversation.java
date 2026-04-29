package com.insightagent.domain;

import java.time.Instant;
import java.util.UUID;

public record Conversation(
        UUID id,
        UUID userId,
        UUID knowledgeBaseId,
        String title,
        Instant createdAt,
        Instant updatedAt
) {
}

