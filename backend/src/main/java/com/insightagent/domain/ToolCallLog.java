package com.insightagent.domain;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record ToolCallLog(
        UUID id,
        String toolName,
        Map<String, Object> arguments,
        Map<String, Object> result,
        boolean success,
        String errorMessage,
        long latencyMs,
        UUID userId,
        Instant createdAt
) {
}

