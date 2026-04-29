package com.insightagent.repository;

import com.insightagent.domain.DocumentEntity;
import com.insightagent.domain.DocumentStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class DocumentRepository {
    private final JdbcTemplate jdbcTemplate;

    private final RowMapper<DocumentEntity> rowMapper = (rs, rowNum) -> new DocumentEntity(
            UUID.fromString(rs.getString("id")),
            UUID.fromString(rs.getString("knowledge_base_id")),
            rs.getString("filename"),
            rs.getString("content_type"),
            rs.getLong("file_size"),
            UUID.fromString(rs.getString("uploaded_by")),
            DocumentStatus.valueOf(rs.getString("status")),
            rs.getString("error_message"),
            rs.getString("extracted_text"),
            rs.getTimestamp("created_at").toInstant(),
            rs.getTimestamp("updated_at").toInstant()
    );

    public DocumentRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public DocumentEntity save(DocumentEntity document) {
        jdbcTemplate.update("""
                        INSERT INTO document(id, knowledge_base_id, filename, content_type, file_size, uploaded_by,
                                             status, error_message, extracted_text, created_at, updated_at)
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """,
                document.id(), document.knowledgeBaseId(), document.filename(), document.contentType(),
                document.fileSize(), document.uploadedBy(), document.status().name(), document.errorMessage(),
                document.extractedText(), document.createdAt(), document.updatedAt());
        return document;
    }

    public Optional<DocumentEntity> findById(UUID id) {
        return jdbcTemplate.query("SELECT * FROM document WHERE id = ?", rowMapper, id)
                .stream().findFirst();
    }

    public List<DocumentEntity> listByKnowledgeBase(UUID knowledgeBaseId) {
        return jdbcTemplate.query("""
                        SELECT * FROM document WHERE knowledge_base_id = ? ORDER BY created_at DESC
                        """, rowMapper, knowledgeBaseId);
    }

    public void updateStatus(UUID id, DocumentStatus status, String errorMessage) {
        jdbcTemplate.update("""
                        UPDATE document SET status = ?, error_message = ?, updated_at = ? WHERE id = ?
                        """, status.name(), errorMessage, Instant.now(), id);
    }

    public void markEmbedded(UUID id, String extractedText) {
        jdbcTemplate.update("""
                        UPDATE document SET status = ?, extracted_text = ?, error_message = NULL, updated_at = ? WHERE id = ?
                        """, DocumentStatus.EMBEDDED.name(), extractedText, Instant.now(), id);
    }
}

