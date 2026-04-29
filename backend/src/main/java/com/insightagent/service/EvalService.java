package com.insightagent.service;

import com.insightagent.common.AppException;
import com.insightagent.domain.EvalDataset;
import com.insightagent.domain.EvalRun;
import com.insightagent.domain.EvalSampleResult;
import com.insightagent.domain.RetrievedChunk;
import com.insightagent.dto.ChatDtos;
import com.insightagent.dto.EvalDtos;
import com.insightagent.repository.EvalRepository;
import com.insightagent.security.UserPrincipal;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class EvalService {
    private static final Pattern CITATION_PATTERN = Pattern.compile("\\[\\d+]");

    private final KnowledgeBaseService knowledgeBaseService;
    private final EvalRepository evalRepository;
    private final ChatService chatService;

    public EvalService(KnowledgeBaseService knowledgeBaseService, EvalRepository evalRepository, ChatService chatService) {
        this.knowledgeBaseService = knowledgeBaseService;
        this.evalRepository = evalRepository;
        this.chatService = chatService;
    }

    public EvalDataset addDataset(EvalDtos.EvalDatasetRequest request, UserPrincipal principal) {
        knowledgeBaseService.requireAccess(request.knowledgeBaseId(), principal);
        return evalRepository.saveDataset(new EvalDataset(
                UUID.randomUUID(),
                request.knowledgeBaseId(),
                request.question(),
                request.expectedAnswer(),
                request.expectedCitationKeywords(),
                Instant.now()
        ));
    }

    public List<EvalDataset> listDatasets(UUID knowledgeBaseId, UserPrincipal principal) {
        knowledgeBaseService.requireAccess(knowledgeBaseId, principal);
        return evalRepository.listDatasets(knowledgeBaseId);
    }

    public EvalDtos.EvalSummary run(UUID knowledgeBaseId, UserPrincipal principal) {
        knowledgeBaseService.requireAccess(knowledgeBaseId, principal);
        List<EvalDataset> samples = evalRepository.listDatasets(knowledgeBaseId);
        if (samples.isEmpty()) {
            throw AppException.badRequest("No eval dataset found for this knowledge base");
        }
        EvalRun run = evalRepository.saveRun(new EvalRun(UUID.randomUUID(), knowledgeBaseId, principal.id(),
                Instant.now(), null, null, null, null));
        List<EvalSampleResult> results = samples.stream()
                .map(sample -> runOne(run.id(), sample, principal))
                .toList();
        double citationRate = results.stream().filter(EvalSampleResult::hasCitation).count() / (double) results.size();
        double keywordHitRate = results.stream()
                .mapToDouble(result -> result.keywordHits().values().stream().filter(Boolean.TRUE::equals).count()
                        / (double) Math.max(1, result.keywordHits().size()))
                .average().orElse(0);
        double avgLatency = results.stream().mapToLong(EvalSampleResult::latencyMs).average().orElse(0);
        evalRepository.finishRun(run.id(), citationRate, keywordHitRate, avgLatency);
        return new EvalDtos.EvalSummary(run.id(), citationRate, keywordHitRate, avgLatency, results);
    }

    public List<EvalRun> listRuns(UUID knowledgeBaseId, UserPrincipal principal) {
        knowledgeBaseService.requireAccess(knowledgeBaseId, principal);
        return evalRepository.listRuns(knowledgeBaseId);
    }

    private EvalSampleResult runOne(UUID runId, EvalDataset sample, UserPrincipal principal) {
        ChatDtos.ChatResult chatResult = chatService.ask(new ChatDtos.ChatRequest(
                null,
                sample.knowledgeBaseId(),
                sample.question(),
                null
        ), principal);
        Map<String, Object> keywordHits = keywordHits(sample.expectedCitationKeywords(), chatResult);
        EvalSampleResult result = new EvalSampleResult(
                UUID.randomUUID(),
                runId,
                sample.id(),
                sample.question(),
                chatResult.answer(),
                chunkMaps(chatResult.retrievedChunks()),
                CITATION_PATTERN.matcher(chatResult.answer()).find(),
                keywordHits,
                chatResult.latencyMs()
        );
        return evalRepository.saveResult(result);
    }

    private Map<String, Object> keywordHits(List<String> keywords, ChatDtos.ChatResult result) {
        String haystack = (result.answer() + " " + result.retrievedChunks().stream()
                .map(RetrievedChunk::content)
                .reduce("", (a, b) -> a + " " + b)).toLowerCase(java.util.Locale.ROOT);
        Map<String, Object> hits = new LinkedHashMap<>();
        for (String keyword : keywords) {
            hits.put(keyword, haystack.contains(keyword.toLowerCase(java.util.Locale.ROOT)));
        }
        return hits;
    }

    private List<Map<String, Object>> chunkMaps(List<RetrievedChunk> chunks) {
        return chunks.stream().map(chunk -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", chunk.id());
            map.put("documentId", chunk.documentId());
            map.put("content", chunk.content());
            map.put("score", chunk.score());
            map.put("citationIndex", chunk.citationIndex());
            return map;
        }).toList();
    }
}

