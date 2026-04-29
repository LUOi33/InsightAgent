package com.insightagent.domain;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record ModelCallLog(
        UUID id,
        String operation,
        long latencyMs,
        Map<String, Object> tokenUsage,
        boolean promptLogged,
        String prompt,
        Instant createdAt
) {
}

