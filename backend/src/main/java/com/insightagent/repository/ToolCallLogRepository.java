package com.insightagent.repository;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.insightagent.common.JdbcJson;
import com.insightagent.domain.ToolCallLog;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public class ToolCallLogRepository {
    private final JdbcTemplate jdbcTemplate;
    private ObjectMapper objectMapper;

    private final RowMapper<ToolCallLog> rowMapper = (rs, rowNum) -> new ToolCallLog(
            UUID.fromString(rs.getString("id")),
            rs.getString("tool_name"),
            JdbcJson.toMap(objectMapper, rs.getString("arguments")),
            JdbcJson.toMap(objectMapper, rs.getString("result")),
            rs.getBoolean("success"),
            rs.getString("error_message"),
            rs.getLong("latency_ms"),
            rs.getString("user_id") == null ? null : UUID.fromString(rs.getString("user_id")),
            rs.getTimestamp("created_at").toInstant()
    );

    public ToolCallLogRepository(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    public ToolCallLog save(ToolCallLog log) {
        jdbcTemplate.update("""
                        INSERT INTO tool_call_log(id, tool_name, arguments, result, success, error_message,
                                                  latency_ms, user_id, created_at)
                        VALUES (?, ?, ?::jsonb, ?::jsonb, ?, ?, ?, ?, ?)
                        """,
                log.id(), log.toolName(), JdbcJson.toJson(objectMapper, log.arguments()),
                JdbcJson.toJson(objectMapper, log.result()), log.success(), log.errorMessage(),
                log.latencyMs(), log.userId(), log.createdAt());
        return log;
    }

    public List<ToolCallLog> listRecent(int limit) {
        return jdbcTemplate.query("""
                        SELECT * FROM tool_call_log ORDER BY created_at DESC LIMIT ?
                        """, rowMapper, limit);
    }
}
