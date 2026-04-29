package com.insightagent.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "insight")
public record InsightProperties(
        Security security,
        Rag rag,
        Ai ai
) {
    public record Security(String jwtSecret, long jwtTtlMinutes) {
    }

    public record Rag(int topK, int maxHistoryMessages, int embeddingDimensions) {
    }

    public record Ai(boolean logPrompts) {
    }
}

