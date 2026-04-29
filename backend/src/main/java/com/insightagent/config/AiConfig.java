package com.insightagent.config;

import com.insightagent.ai.DeterministicEmbeddingModel;
import com.insightagent.ai.LocalRagChatModel;
import com.insightagent.service.EnterpriseToolService;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AiConfig {
    @Bean
    EmbeddingModel embeddingModel(InsightProperties properties) {
        return new DeterministicEmbeddingModel(properties.rag().embeddingDimensions());
    }

    @Bean
    ChatModel chatModel() {
        return new LocalRagChatModel();
    }

    @Bean
    ToolCallbackProvider enterpriseToolCallbackProvider(EnterpriseToolService toolService) {
        return MethodToolCallbackProvider.builder()
                .toolObjects(toolService)
                .build();
    }
}

