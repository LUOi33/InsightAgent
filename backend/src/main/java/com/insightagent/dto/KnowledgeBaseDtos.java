package com.insightagent.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class KnowledgeBaseDtos {
    private KnowledgeBaseDtos() {
    }

    public record UpsertKnowledgeBaseRequest(
            @NotBlank @Size(max = 160) String name,
            @Size(max = 2000) String description
    ) {
    }
}

