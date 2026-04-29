package com.insightagent.dto;

import com.insightagent.domain.EvalSampleResult;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

public final class EvalDtos {
    private EvalDtos() {
    }

    public record EvalDatasetRequest(
            @NotNull UUID knowledgeBaseId,
            @NotBlank String question,
            @NotBlank String expectedAnswer,
            @NotEmpty List<String> expectedCitationKeywords
    ) {
    }

    public record RunEvalRequest(@NotNull UUID knowledgeBaseId) {
    }

    public record EvalSummary(
            UUID runId,
            double citationRate,
            double keywordHitRate,
            double avgLatencyMs,
            List<EvalSampleResult> results
    ) {
    }
}

