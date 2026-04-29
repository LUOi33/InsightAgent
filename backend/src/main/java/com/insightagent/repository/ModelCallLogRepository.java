package com.insightagent.repository;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.insightagent.common.JdbcJson;
import com.insightagent.domain.ModelCallLog;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public class ModelCallLogRepository {
    private final JdbcTemplate jdbcTemplate;
    private ObjectMapper objectMapper;

    private final RowMapper<ModelCallLog> rowMapper = (rs, rowNum) -> new ModelCallLog(
            UUID.fromString(rs.getString("id")),
            rs.getString("operation"),
            rs.getLong("latency_ms"),
            JdbcJson.toMap(objectMapper, rs.getString("token_usage")),
            rs.getBoolean("prompt_logged"),
            rs.getString("prompt"),
            rs.getTimestamp("created_at").toInstant()
    );

    public ModelCallLogRepository(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    public ModelCallLog save(ModelCallLog log) {
        jdbcTemplate.update("""
                        INSERT INTO model_call_log(id, operation, latency_ms, token_usage, prompt_logged, prompt, created_at)
                        VALUES (?, ?, ?, ?::jsonb, ?, ?, ?)
                        """,
                log.id(), log.operation(), log.latencyMs(), JdbcJson.toJson(objectMapper, log.tokenUsage()),
                log.promptLogged(), log.prompt(), log.createdAt());
        return log;
    }

    public List<ModelCallLog> listRecent(int limit) {
        return jdbcTemplate.query("""
                        SELECT * FROM model_call_log ORDER BY created_at DESC LIMIT ?
                        """, rowMapper, limit);
    }
}
