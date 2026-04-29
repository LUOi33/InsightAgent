package com.insightagent;

import com.insightagent.domain.ChatMessage;
import com.insightagent.domain.MessageRole;
import com.insightagent.domain.RetrievedChunk;
import com.insightagent.service.RagPromptBuilder;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class RagPromptBuilderTest {
    private final RagPromptBuilder builder = new RagPromptBuilder();

    @Test
    void includesCitationIndexedContext() {
        String prompt = builder.build(List.of(chunk(1, "refund requires manager approval")), List.of(), "refund?", false);
        assertThat(prompt).contains("[1] source=policy.md").contains("refund requires manager approval");
    }

    @Test
    void includesConversationHistory() {
        ChatMessage history = new ChatMessage(UUID.randomUUID(), UUID.randomUUID(), MessageRole.USER,
                "previous question", List.of(), Map.of(), Instant.now());
        String prompt = builder.build(List.of(chunk(1, "answer")), List.of(history), "next?", false);
        assertThat(prompt).contains("USER: previous question");
    }

    @Test
    void marksNoRelevantContext() {
        String prompt = builder.build(List.of(), List.of(), "unknown?", true);
        assertThat(prompt).contains("NO_RELEVANT_CONTEXT=true");
    }

    private RetrievedChunk chunk(int citationIndex, String content) {
        return new RetrievedChunk(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), content,
                0, 10, Map.of("filename", "policy.md"), 0.91, citationIndex);
    }
}

