package com.insightagent.repository;

import com.insightagent.domain.Conversation;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class ConversationRepository {
    private final JdbcTemplate jdbcTemplate;

    private final RowMapper<Conversation> rowMapper = (rs, rowNum) -> new Conversation(
            UUID.fromString(rs.getString("id")),
            UUID.fromString(rs.getString("user_id")),
            rs.getString("knowledge_base_id") == null ? null : UUID.fromString(rs.getString("knowledge_base_id")),
            rs.getString("title"),
            rs.getTimestamp("created_at").toInstant(),
            rs.getTimestamp("updated_at").toInstant()
    );

    public ConversationRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Conversation save(Conversation conversation) {
        jdbcTemplate.update("""
                        INSERT INTO conversation(id, user_id, knowledge_base_id, title, created_at, updated_at)
                        VALUES (?, ?, ?, ?, ?, ?)
                        """,
                conversation.id(), conversation.userId(), conversation.knowledgeBaseId(), conversation.title(),
                conversation.createdAt(), conversation.updatedAt());
        return conversation;
    }

    public Optional<Conversation> findForUser(UUID id, UUID userId, boolean admin) {
        if (admin) {
            return jdbcTemplate.query("SELECT * FROM conversation WHERE id = ?", rowMapper, id).stream().findFirst();
        }
        return jdbcTemplate.query("SELECT * FROM conversation WHERE id = ? AND user_id = ?", rowMapper, id, userId)
                .stream().findFirst();
    }

    public List<Conversation> listForUser(UUID userId) {
        return jdbcTemplate.query("""
                        SELECT * FROM conversation WHERE user_id = ? ORDER BY updated_at DESC
                        """, rowMapper, userId);
    }

    public void touch(UUID id) {
        jdbcTemplate.update("UPDATE conversation SET updated_at = ? WHERE id = ?", Instant.now(), id);
    }
}

