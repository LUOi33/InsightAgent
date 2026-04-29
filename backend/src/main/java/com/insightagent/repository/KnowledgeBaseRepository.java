package com.insightagent.repository;

import com.insightagent.domain.KnowledgeBase;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class KnowledgeBaseRepository {
    private final JdbcTemplate jdbcTemplate;

    private final RowMapper<KnowledgeBase> rowMapper = (rs, rowNum) -> new KnowledgeBase(
            UUID.fromString(rs.getString("id")),
            rs.getString("name"),
            rs.getString("description"),
            UUID.fromString(rs.getString("owner_id")),
            rs.getTimestamp("created_at").toInstant(),
            rs.getTimestamp("updated_at").toInstant()
    );

    public KnowledgeBaseRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public KnowledgeBase save(KnowledgeBase knowledgeBase) {
        jdbcTemplate.update("""
                        INSERT INTO knowledge_base(id, name, description, owner_id, created_at, updated_at)
                        VALUES (?, ?, ?, ?, ?, ?)
                        """,
                knowledgeBase.id(), knowledgeBase.name(), knowledgeBase.description(), knowledgeBase.ownerId(),
                knowledgeBase.createdAt(), knowledgeBase.updatedAt());
        return knowledgeBase;
    }

    public Optional<KnowledgeBase> findById(UUID id) {
        return jdbcTemplate.query("SELECT * FROM knowledge_base WHERE id = ?", rowMapper, id)
                .stream().findFirst();
    }

    public List<KnowledgeBase> listForUser(UUID userId, boolean admin) {
        if (admin) {
            return jdbcTemplate.query("SELECT * FROM knowledge_base ORDER BY updated_at DESC", rowMapper);
        }
        return jdbcTemplate.query("""
                        SELECT * FROM knowledge_base WHERE owner_id = ? ORDER BY updated_at DESC
                        """, rowMapper, userId);
    }

    public KnowledgeBase update(KnowledgeBase knowledgeBase) {
        Instant updatedAt = Instant.now();
        jdbcTemplate.update("""
                        UPDATE knowledge_base SET name = ?, description = ?, updated_at = ? WHERE id = ?
                        """,
                knowledgeBase.name(), knowledgeBase.description(), updatedAt, knowledgeBase.id());
        return new KnowledgeBase(knowledgeBase.id(), knowledgeBase.name(), knowledgeBase.description(),
                knowledgeBase.ownerId(), knowledgeBase.createdAt(), updatedAt);
    }

    public void delete(UUID id) {
        jdbcTemplate.update("DELETE FROM knowledge_base WHERE id = ?", id);
    }
}

