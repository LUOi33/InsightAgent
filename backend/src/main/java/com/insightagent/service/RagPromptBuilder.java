package com.insightagent.service;

import com.insightagent.domain.ChatMessage;
import com.insightagent.domain.RetrievedChunk;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class RagPromptBuilder {
    public String build(List<RetrievedChunk> chunks, List<ChatMessage> history, String question, boolean noRelevantContext) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("""
                You are InsightAgent, an enterprise knowledge-base assistant.
                Answer only from the provided CONTEXT.
                If CONTEXT is empty or not relevant, say you cannot answer from existing materials.
                Every factual claim must include citation markers like [1] or [2].
                NO_RELEVANT_CONTEXT=%s

                HISTORY:
                """.formatted(noRelevantContext));
        for (ChatMessage message : history) {
            prompt.append(message.role()).append(": ").append(message.content()).append('\n');
        }
        prompt.append("\nCONTEXT:\n");
        for (RetrievedChunk chunk : chunks) {
            String source = String.valueOf(chunk.metadata().getOrDefault("filename", "unknown"));
            prompt.append('[').append(chunk.citationIndex()).append("] source=")
                    .append(source)
                    .append(" chunk=")
                    .append(chunk.chunkIndex())
                    .append(" score=")
                    .append(String.format(java.util.Locale.ROOT, "%.4f", chunk.score()))
                    .append('\n')
                    .append(chunk.content())
                    .append("\n\n");
        }
        prompt.append("QUESTION: ").append(question).append('\n');
        return prompt.toString();
    }
}

