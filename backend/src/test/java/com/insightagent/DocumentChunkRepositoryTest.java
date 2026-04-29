package com.insightagent;

import com.insightagent.ai.DeterministicEmbeddingModel;
import com.insightagent.domain.DocumentChunk;
import com.insightagent.domain.DocumentEntity;
import com.insightagent.domain.DocumentStatus;
import com.insightagent.domain.KnowledgeBase;
import com.insightagent.domain.RetrievedChunk;
import com.insightagent.domain.UserAccount;
import com.insightagent.repository.DocumentChunkRepository;
import com.insightagent.repository.DocumentRepository;
import com.insightagent.repository.KnowledgeBaseRepository;
import com.insightagent.repository.UserRepository;
import com.insightagent.security.Role;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
class DocumentChunkRepositoryTest {
    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("pgvector/pgvector:pg16")
            .withDatabaseName("insight_agent_test")
            .withUsername("insight")
            .withPassword("insight");

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.data.redis.host", () -> "localhost");
    }

    @Autowired
    UserRepository userRepository;
    @Autowired
    KnowledgeBaseRepository knowledgeBaseRepository;
    @Autowired
    DocumentRepository documentRepository;
    @Autowired
    DocumentChunkRepository chunkRepository;

    private final DeterministicEmbeddingModel embeddingModel = new DeterministicEmbeddingModel(384);

    @Test
    void searchesMostSimilarChunksWithPgvector() {
        UUID kbId = seedChunks();
        List<RetrievedChunk> chunks = chunkRepository.search(kbId, embeddingModel.embedText("refund amount order"), 2);
        assertThat(chunks).hasSize(2);
        assertThat(chunks.getFirst().content()).contains("refund");
    }

    @Test
    void countsChunksByKnowledgeBase() {
        UUID kbId = seedChunks();
        assertThat(chunkRepository.countByKnowledgeBase(kbId)).isEqualTo(2);
    }

    @Test
    void listsChunkMetadata() {
        UUID kbId = seedChunks();
        assertThat(chunkRepository.listByKnowledgeBase(kbId).getFirst().metadata()).containsEntry("filename", "policy.md");
    }

    private UUID seedChunks() {
        UUID userId = UUID.randomUUID();
        userRepository.save(new UserAccount(userId, "user-" + userId, "hash", Role.ADMIN, Instant.now()));
        KnowledgeBase kb = knowledgeBaseRepository.save(new KnowledgeBase(UUID.randomUUID(), "Policies", "test", userId, Instant.now(), Instant.now()));
        DocumentEntity document = documentRepository.save(new DocumentEntity(UUID.randomUUID(), kb.id(), "policy.md",
                "text/markdown", 128, userId, DocumentStatus.EMBEDDED, null, "refund policy", Instant.now(), Instant.now()));
        chunkRepository.saveAll(List.of(
                chunk(document, kb.id(), 0, "refund amount is calculated from paid order amount"),
                chunk(document, kb.id(), 1, "shipping status is available from the order tracking page")
        ));
        return kb.id();
    }

    private DocumentChunk chunk(DocumentEntity document, UUID kbId, int index, String content) {
        return new DocumentChunk(UUID.randomUUID(), document.id(), kbId, content, index, 12,
                Map.of("filename", document.filename()), embeddingModel.embedText(content), Instant.now());
    }
}
