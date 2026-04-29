package com.insightagent.domain;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record EvalDataset(
        UUID id,
        UUID knowledgeBaseId,
        String question,
        String expectedAnswer,
        List<String> expectedCitationKeywords,
        Instant createdAt
) {
}

