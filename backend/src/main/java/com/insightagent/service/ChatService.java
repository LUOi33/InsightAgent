package com.insightagent.service;

import com.insightagent.config.InsightProperties;
import com.insightagent.domain.ChatMessage;
import com.insightagent.domain.Conversation;
import com.insightagent.domain.MessageRole;
import com.insightagent.domain.ModelCallLog;
import com.insightagent.domain.RetrievedChunk;
import com.insightagent.dto.ChatDtos;
import com.insightagent.repository.ConversationRepository;
import com.insightagent.repository.DocumentChunkRepository;
import com.insightagent.repository.MessageRepository;
import com.insightagent.repository.ModelCallLogRepository;
import com.insightagent.security.Role;
import com.insightagent.security.UserPrincipal;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class ChatService {
    private static final Pattern CITATION_PATTERN = Pattern.compile("\\[\\d+]");

    private final KnowledgeBaseService knowledgeBaseService;
    private final DocumentChunkRepository chunkRepository;
    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final ModelCallLogRepository modelCallLogRepository;
    private final EmbeddingModel embeddingModel;
    private final ChatModel chatModel;
    private final RagPromptBuilder promptBuilder;
    private final InsightProperties properties;
    private final MeterRegistry meterRegistry;

    public ChatService(KnowledgeBaseService knowledgeBaseService,
                       DocumentChunkRepository chunkRepository,
                       ConversationRepository conversationRepository,
                       MessageRepository messageRepository,
                       ModelCallLogRepository modelCallLogRepository,
                       EmbeddingModel embeddingModel,
                       ChatModel chatModel,
                       RagPromptBuilder promptBuilder,
                       InsightProperties properties,
                       MeterRegistry meterRegistry) {
        this.knowledgeBaseService = knowledgeBaseService;
        this.chunkRepository = chunkRepository;
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.modelCallLogRepository = modelCallLogRepository;
        this.embeddingModel = embeddingModel;
        this.chatModel = chatModel;
        this.promptBuilder = promptBuilder;
        this.properties = properties;
        this.meterRegistry = meterRegistry;
    }

    public ChatDtos.ChatResult ask(ChatDtos.ChatRequest request, UserPrincipal principal) {
        Instant started = Instant.now();
        knowledgeBaseService.requireAccess(request.knowledgeBaseId(), principal);
        Conversation conversation = resolveConversation(request, principal);

        int topK = request.topK() == null ? properties.rag().topK() : request.topK();
        float[] questionEmbedding = Timer.builder("insight.embedding")
                .tag("operation", "question")
                .register(meterRegistry)
                .record(() -> embeddingModel.embed(request.question()));
        List<RetrievedChunk> retrieved = Timer.builder("insight.rag.retrieve")
                .register(meterRegistry)
                .record(() -> chunkRepository.search(request.knowledgeBaseId(), questionEmbedding, topK));
        boolean noRelevantContext = retrieved.isEmpty() || !hasKeywordOverlap(request.question(), retrieved);

        List<ChatMessage> history = messageRepository.listLatest(conversation.id(), properties.rag().maxHistoryMessages());
        String prompt = promptBuilder.build(retrieved, history, request.question(), noRelevantContext);

        Instant modelStarted = Instant.now();
        String answer = Timer.builder("insight.model.chat")
                .register(meterRegistry)
                .record(() -> chatModel.call(new Prompt(prompt)).getResult().getOutput().getText());
        long modelLatency = Duration.between(modelStarted, Instant.now()).toMillis();
        if (!noRelevantContext && !CITATION_PATTERN.matcher(answer).find() && !retrieved.isEmpty()) {
            answer = answer + " [1]";
        }

        Map<String, Object> tokenUsage = Map.of(
                "promptEstimate", estimateTokens(prompt),
                "completionEstimate", estimateTokens(answer)
        );
        modelCallLogRepository.save(new ModelCallLog(
                UUID.randomUUID(),
                "chat",
                modelLatency,
                tokenUsage,
                properties.ai().logPrompts(),
                properties.ai().logPrompts() ? prompt : null,
                Instant.now()
        ));

        messageRepository.save(new ChatMessage(UUID.randomUUID(), conversation.id(), MessageRole.USER,
                request.question(), List.of(), Map.of(), Instant.now()));
        List<Map<String, Object>> citationMaps = citationMaps(retrieved);
        messageRepository.save(new ChatMessage(UUID.randomUUID(), conversation.id(), MessageRole.ASSISTANT,
                answer, citationMaps, tokenUsage, Instant.now()));
        conversationRepository.touch(conversation.id());

        long latency = Duration.between(started, Instant.now()).toMillis();
        return new ChatDtos.ChatResult(
                conversation.id(),
                answer,
                citations(retrieved),
                retrieved,
                latency,
                tokenUsage
        );
    }

    public List<Conversation> listConversations(UserPrincipal principal) {
        return conversationRepository.listForUser(principal.id());
    }

    public List<ChatMessage> listMessages(UUID conversationId, UserPrincipal principal) {
        conversationRepository.findForUser(conversationId, principal.id(), principal.role() == Role.ADMIN)
                .orElseThrow(() -> com.insightagent.common.AppException.notFound("Conversation not found"));
        return messageRepository.listByConversation(conversationId);
    }

    private Conversation resolveConversation(ChatDtos.ChatRequest request, UserPrincipal principal) {
        if (request.conversationId() != null) {
            return conversationRepository.findForUser(request.conversationId(), principal.id(), principal.role() == Role.ADMIN)
                    .orElseThrow(() -> com.insightagent.common.AppException.notFound("Conversation not found"));
        }
        Instant now = Instant.now();
        String title = request.question().length() > 60 ? request.question().substring(0, 60) : request.question();
        return conversationRepository.save(new Conversation(UUID.randomUUID(), principal.id(),
                request.knowledgeBaseId(), title, now, now));
    }

    private boolean hasKeywordOverlap(String question, List<RetrievedChunk> chunks) {
        Set<String> tokens = tokenize(question);
        if (tokens.isEmpty()) {
            return true;
        }
        String joined = chunks.stream().map(RetrievedChunk::content)
                .collect(Collectors.joining(" "))
                .toLowerCase(Locale.ROOT);
        for (String token : tokens) {
            if (joined.contains(token)) {
                return true;
            }
        }
        return chunks.getFirst().score() > 0.35;
    }

    private Set<String> tokenize(String text) {
        return Pattern.compile("[\\p{L}\\p{N}]{2,}")
                .matcher(text.toLowerCase(Locale.ROOT))
                .results()
                .map(match -> match.group())
                .filter(token -> token.length() > 1)
                .limit(20)
                .collect(Collectors.toSet());
    }

    private List<ChatDtos.Citation> citations(List<RetrievedChunk> chunks) {
        List<ChatDtos.Citation> citations = new ArrayList<>();
        for (RetrievedChunk chunk : chunks) {
            citations.add(new ChatDtos.Citation(
                    chunk.citationIndex(),
                    chunk.id(),
                    chunk.documentId(),
                    String.valueOf(chunk.metadata().getOrDefault("filename", "unknown")),
                    chunk.score()
            ));
        }
        return citations;
    }

    private List<Map<String, Object>> citationMaps(List<RetrievedChunk> chunks) {
        return citations(chunks).stream()
                .map(citation -> {
                    Map<String, Object> map = new LinkedHashMap<>();
                    map.put("index", citation.index());
                    map.put("chunkId", citation.chunkId());
                    map.put("documentId", citation.documentId());
                    map.put("filename", citation.filename());
                    map.put("score", citation.score());
                    return map;
                })
                .toList();
    }

    private int estimateTokens(String text) {
        return Math.max(1, text == null ? 0 : text.length() / 4);
    }
}

