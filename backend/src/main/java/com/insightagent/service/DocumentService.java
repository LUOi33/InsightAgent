package com.insightagent.service;

import com.insightagent.domain.DocumentChunk;
import com.insightagent.domain.DocumentEntity;
import com.insightagent.domain.DocumentStatus;
import com.insightagent.dto.DocumentDtos;
import com.insightagent.repository.DocumentChunkRepository;
import com.insightagent.repository.DocumentRepository;
import com.insightagent.security.UserPrincipal;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class DocumentService {
    private final KnowledgeBaseService knowledgeBaseService;
    private final DocumentRepository documentRepository;
    private final DocumentChunkRepository chunkRepository;
    private final DocumentParser documentParser;
    private final TextChunker textChunker;
    private final EmbeddingModel embeddingModel;
    private final MeterRegistry meterRegistry;

    public DocumentService(KnowledgeBaseService knowledgeBaseService,
                           DocumentRepository documentRepository,
                           DocumentChunkRepository chunkRepository,
                           DocumentParser documentParser,
                           TextChunker textChunker,
                           EmbeddingModel embeddingModel,
                           MeterRegistry meterRegistry) {
        this.knowledgeBaseService = knowledgeBaseService;
        this.documentRepository = documentRepository;
        this.chunkRepository = chunkRepository;
        this.documentParser = documentParser;
        this.textChunker = textChunker;
        this.embeddingModel = embeddingModel;
        this.meterRegistry = meterRegistry;
    }

    public DocumentDtos.UploadResult upload(UUID knowledgeBaseId, MultipartFile file, UserPrincipal principal) {
        knowledgeBaseService.requireAccess(knowledgeBaseId, principal);
        Instant now = Instant.now();
        DocumentEntity document = new DocumentEntity(
                UUID.randomUUID(),
                knowledgeBaseId,
                file.getOriginalFilename() == null ? "document" : file.getOriginalFilename(),
                file.getContentType() == null ? "application/octet-stream" : file.getContentType(),
                file.getSize(),
                principal.id(),
                DocumentStatus.UPLOADED,
                null,
                null,
                now,
                now
        );
        documentRepository.save(document);
        try {
            documentRepository.updateStatus(document.id(), DocumentStatus.PARSING, null);
            String text = Timer.builder("insight.document.parse")
                    .register(meterRegistry)
                    .record(() -> documentParser.parse(file));
            List<String> chunkTexts = textChunker.chunk(text);
            List<DocumentChunk> chunks = new ArrayList<>();
            for (int i = 0; i < chunkTexts.size(); i++) {
                String content = chunkTexts.get(i);
                float[] embedding = Timer.builder("insight.embedding")
                        .register(meterRegistry)
                        .record(() -> embeddingModel.embed(content));
                chunks.add(new DocumentChunk(
                        UUID.randomUUID(),
                        document.id(),
                        knowledgeBaseId,
                        content,
                        i,
                        textChunker.estimateTokens(content),
                        Map.of("filename", document.filename(), "contentType", document.contentType()),
                        embedding,
                        Instant.now()
                ));
            }
            chunkRepository.deleteByDocumentId(document.id());
            chunkRepository.saveAll(chunks);
            documentRepository.markEmbedded(document.id(), text);
            DocumentEntity embedded = documentRepository.findById(document.id()).orElse(document);
            return new DocumentDtos.UploadResult(toView(embedded), chunks.size());
        } catch (RuntimeException ex) {
            documentRepository.updateStatus(document.id(), DocumentStatus.FAILED, ex.getMessage());
            throw ex;
        }
    }

    public List<DocumentDtos.DocumentView> list(UUID knowledgeBaseId, UserPrincipal principal) {
        knowledgeBaseService.requireAccess(knowledgeBaseId, principal);
        return documentRepository.listByKnowledgeBase(knowledgeBaseId).stream()
                .map(this::toView)
                .toList();
    }

    private DocumentDtos.DocumentView toView(DocumentEntity document) {
        return new DocumentDtos.DocumentView(
                document.id(),
                document.knowledgeBaseId(),
                document.filename(),
                document.contentType(),
                document.fileSize(),
                document.uploadedBy(),
                document.status(),
                document.errorMessage(),
                document.createdAt(),
                document.updatedAt()
        );
    }
}

