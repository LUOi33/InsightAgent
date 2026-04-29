package com.insightagent.repository;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.insightagent.common.JdbcJson;
import com.insightagent.domain.EvalDataset;
import com.insightagent.domain.EvalRun;
import com.insightagent.domain.EvalSampleResult;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public class EvalRepository {
    private final JdbcTemplate jdbcTemplate;
    private ObjectMapper objectMapper;

    private final RowMapper<EvalDataset> datasetMapper = (rs, rowNum) -> new EvalDataset(
            UUID.fromString(rs.getString("id")),
            UUID.fromString(rs.getString("knowledge_base_id")),
            rs.getString("question"),
            rs.getString("expected_answer"),
            JdbcJson.stringArray(rs.getArray("expected_citation_keywords")),
            rs.getTimestamp("created_at").toInstant()
    );

    private final RowMapper<EvalRun> runMapper = (rs, rowNum) -> new EvalRun(
            UUID.fromString(rs.getString("id")),
            UUID.fromString(rs.getString("knowledge_base_id")),
            UUID.fromString(rs.getString("started_by")),
            rs.getTimestamp("started_at").toInstant(),
            rs.getTimestamp("finished_at") == null ? null : rs.getTimestamp("finished_at").toInstant(),
            (Double) rs.getObject("citation_rate"),
            (Double) rs.getObject("keyword_hit_rate"),
            (Double) rs.getObject("avg_latency_ms")
    );

    private final RowMapper<EvalSampleResult> resultMapper = (rs, rowNum) -> new EvalSampleResult(
            UUID.fromString(rs.getString("id")),
            UUID.fromString(rs.getString("run_id")),
            UUID.fromString(rs.getString("dataset_id")),
            rs.getString("question"),
            rs.getString("answer"),
            JdbcJson.toListOfMaps(objectMapper, rs.getString("retrieved_chunks")),
            rs.getBoolean("has_citation"),
            JdbcJson.toMap(objectMapper, rs.getString("keyword_hits")),
            rs.getLong("latency_ms")
    );

    public EvalRepository(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    public EvalDataset saveDataset(EvalDataset dataset) {
        jdbcTemplate.update(connection -> {
            var ps = connection.prepareStatement("""
                    INSERT INTO eval_dataset(id, knowledge_base_id, question, expected_answer,
                                             expected_citation_keywords, created_at)
                    VALUES (?, ?, ?, ?, ?, ?)
                    """);
            ps.setObject(1, dataset.id());
            ps.setObject(2, dataset.knowledgeBaseId());
            ps.setString(3, dataset.question());
            ps.setString(4, dataset.expectedAnswer());
            ps.setArray(5, connection.createArrayOf("text", dataset.expectedCitationKeywords().toArray()));
            ps.setTimestamp(6, Timestamp.from(dataset.createdAt()));
            return ps;
        });
        return dataset;
    }

    public List<EvalDataset> listDatasets(UUID knowledgeBaseId) {
        return jdbcTemplate.query("""
                        SELECT * FROM eval_dataset WHERE knowledge_base_id = ? ORDER BY created_at DESC
                        """, datasetMapper, knowledgeBaseId);
    }

    public EvalRun saveRun(EvalRun run) {
        jdbcTemplate.update("""
                        INSERT INTO eval_run(id, knowledge_base_id, started_by, started_at)
                        VALUES (?, ?, ?, ?)
                        """, run.id(), run.knowledgeBaseId(), run.startedBy(), run.startedAt());
        return run;
    }

    public void finishRun(UUID runId, double citationRate, double keywordHitRate, double avgLatencyMs) {
        jdbcTemplate.update("""
                        UPDATE eval_run
                        SET finished_at = ?, citation_rate = ?, keyword_hit_rate = ?, avg_latency_ms = ?
                        WHERE id = ?
                        """, Instant.now(), citationRate, keywordHitRate, avgLatencyMs, runId);
    }

    public List<EvalRun> listRuns(UUID knowledgeBaseId) {
        return jdbcTemplate.query("""
                        SELECT * FROM eval_run WHERE knowledge_base_id = ? ORDER BY started_at DESC
                        """, runMapper, knowledgeBaseId);
    }

    public EvalSampleResult saveResult(EvalSampleResult result) {
        jdbcTemplate.update("""
                        INSERT INTO eval_sample_result(id, run_id, dataset_id, question, answer, retrieved_chunks,
                                                       has_citation, keyword_hits, latency_ms)
                        VALUES (?, ?, ?, ?, ?, ?::jsonb, ?, ?::jsonb, ?)
                        """,
                result.id(), result.runId(), result.datasetId(), result.question(), result.answer(),
                JdbcJson.toJson(objectMapper, result.retrievedChunks()), result.hasCitation(),
                JdbcJson.toJson(objectMapper, result.keywordHits()), result.latencyMs());
        return result;
    }

    public List<EvalSampleResult> listResults(UUID runId) {
        return jdbcTemplate.query("""
                        SELECT * FROM eval_sample_result WHERE run_id = ?
                        """, resultMapper, runId);
    }
}
