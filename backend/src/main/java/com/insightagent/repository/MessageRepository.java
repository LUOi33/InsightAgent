package com.insightagent.repository;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.insightagent.common.JdbcJson;
import com.insightagent.domain.ChatMessage;
import com.insightagent.domain.MessageRole;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public class MessageRepository {
    private final JdbcTemplate jdbcTemplate;
    private ObjectMapper objectMapper;

    private final RowMapper<ChatMessage> rowMapper = (rs, rowNum) -> new ChatMessage(
            UUID.fromString(rs.getString("id")),
            UUID.fromString(rs.getString("conversation_id")),
            MessageRole.valueOf(rs.getString("role")),
            rs.getString("content"),
            JdbcJson.toListOfMaps(objectMapper, rs.getString("citations")),
            JdbcJson.toMap(objectMapper, rs.getString("token_usage")),
            rs.getTimestamp("created_at").toInstant()
    );

    public MessageRepository(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    public ChatMessage save(ChatMessage message) {
        jdbcTemplate.update("""
                        INSERT INTO message(id, conversation_id, role, content, citations, token_usage, created_at)
                        VALUES (?, ?, ?, ?, ?::jsonb, ?::jsonb, ?)
                        """,
                message.id(), message.conversationId(), message.role().name(), message.content(),
                JdbcJson.toJson(objectMapper, message.citations()),
                JdbcJson.toJson(objectMapper, message.tokenUsage()),
                message.createdAt());
        return message;
    }

    public List<ChatMessage> listByConversation(UUID conversationId) {
        return jdbcTemplate.query("""
                        SELECT * FROM message WHERE conversation_id = ? ORDER BY created_at ASC
                        """, rowMapper, conversationId);
    }

    public List<ChatMessage> listLatest(UUID conversationId, int limit) {
        return jdbcTemplate.query("""
                        SELECT * FROM (
                            SELECT * FROM message WHERE conversation_id = ? ORDER BY created_at DESC LIMIT ?
                        ) m ORDER BY created_at ASC
                        """, rowMapper, conversationId, limit);
    }
}
