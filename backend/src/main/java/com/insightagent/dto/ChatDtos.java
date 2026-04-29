package com.insightagent.dto;

import com.insightagent.domain.RetrievedChunk;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class ChatDtos {
    private ChatDtos() {
    }

    public record ChatRequest(
            UUID conversationId,
            @NotNull UUID knowledgeBaseId,
            @NotBlank String question,
            @Positive Integer topK
    ) {
    }

    public record Citation(int index, UUID chunkId, UUID documentId, String filename, double score) {
    }

    public record ChatResult(
            UUID conversationId,
            String answer,
            List<Citation> citations,
            List<RetrievedChunk> retrievedChunks,
            long latencyMs,
            Map<String, Object> tokenUsage
    ) {
    }
}

