package com.insightagent.repository;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.insightagent.common.JdbcJson;
import com.insightagent.common.VectorCodec;
import com.insightagent.domain.DocumentChunk;
import com.insightagent.domain.RetrievedChunk;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Repository
public class DocumentChunkRepository {
    private final JdbcTemplate jdbcTemplate;
    private ObjectMapper objectMapper;

    private final RowMapper<DocumentChunk> rowMapper = (rs, rowNum) -> new DocumentChunk(
            UUID.fromString(rs.getString("id")),
            UUID.fromString(rs.getString("document_id")),
            UUID.fromString(rs.getString("knowledge_base_id")),
            rs.getString("content"),
            rs.getInt("chunk_index"),
            rs.getInt("token_estimate"),
            JdbcJson.toMap(objectMapper, rs.getString("metadata")),
            VectorCodec.parsePgVector(rs.getString("embedding_text")),
            rs.getTimestamp("created_at").toInstant()
    );

    public DocumentChunkRepository(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    public void saveAll(List<DocumentChunk> chunks) {
        for (DocumentChunk chunk : chunks) {
            jdbcTemplate.update("""
                            INSERT INTO document_chunk(id, document_id, knowledge_base_id, content, chunk_index,
                                                       token_estimate, metadata, embedding, created_at)
                            VALUES (?, ?, ?, ?, ?, ?, ?::jsonb, ?::vector, ?)
                            """,
                    chunk.id(), chunk.documentId(), chunk.knowledgeBaseId(), chunk.content(), chunk.chunkIndex(),
                    chunk.tokenEstimate(), JdbcJson.toJson(objectMapper, chunk.metadata()),
                    VectorCodec.toPgVector(chunk.embedding()), chunk.createdAt());
        }
    }

    public void deleteByDocumentId(UUID documentId) {
        jdbcTemplate.update("DELETE FROM document_chunk WHERE document_id = ?", documentId);
    }

    public List<DocumentChunk> listByKnowledgeBase(UUID knowledgeBaseId) {
        return jdbcTemplate.query("""
                        SELECT *, embedding::text AS embedding_text
                        FROM document_chunk
                        WHERE knowledge_base_id = ?
                        ORDER BY chunk_index
                        """, rowMapper, knowledgeBaseId);
    }

    public List<RetrievedChunk> search(UUID knowledgeBaseId, float[] embedding, int topK) {
        String vector = VectorCodec.toPgVector(embedding);
        return jdbcTemplate.query("""
                        SELECT id, document_id, knowledge_base_id, content, chunk_index, token_estimate, metadata,
                               1 - (embedding <=> ?::vector) AS score
                        FROM document_chunk
                        WHERE knowledge_base_id = ?
                        ORDER BY embedding <=> ?::vector
                        LIMIT ?
                        """,
                (rs, rowNum) -> new RetrievedChunk(
                        UUID.fromString(rs.getString("id")),
                        UUID.fromString(rs.getString("document_id")),
                        UUID.fromString(rs.getString("knowledge_base_id")),
                        rs.getString("content"),
                        rs.getInt("chunk_index"),
                        rs.getInt("token_estimate"),
                        JdbcJson.toMap(objectMapper, rs.getString("metadata")),
                        rs.getDouble("score"),
                        rowNum + 1
                ),
                vector, knowledgeBaseId, vector, topK);
    }

    public long countByKnowledgeBase(UUID knowledgeBaseId) {
        Long count = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM document_chunk WHERE knowledge_base_id = ?",
                Long.class,
                knowledgeBaseId
        );
        return count == null ? 0 : count;
    }
}
