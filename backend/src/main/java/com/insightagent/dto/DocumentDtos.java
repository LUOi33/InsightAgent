package com.insightagent.dto;

import com.insightagent.domain.DocumentStatus;

import java.time.Instant;
import java.util.UUID;

public final class DocumentDtos {
    private DocumentDtos() {
    }

    public record DocumentView(
            UUID id,
            UUID knowledgeBaseId,
            String filename,
            String contentType,
            long fileSize,
            UUID uploadedBy,
            DocumentStatus status,
            String errorMessage,
            Instant createdAt,
            Instant updatedAt
    ) {
    }

    public record UploadResult(DocumentView document, int chunksCreated) {
    }
}

