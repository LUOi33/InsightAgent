package com.insightagent.domain;

import java.time.Instant;
import java.util.UUID;

public record KnowledgeBase(
        UUID id,
        String name,
        String description,
        UUID ownerId,
        Instant createdAt,
        Instant updatedAt
) {
}

