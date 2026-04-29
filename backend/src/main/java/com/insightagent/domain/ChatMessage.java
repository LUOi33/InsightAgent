package com.insightagent.domain;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record ChatMessage(
        UUID id,
        UUID conversationId,
        MessageRole role,
        String content,
        List<Map<String, Object>> citations,
        Map<String, Object> tokenUsage,
        Instant createdAt
) {
}

