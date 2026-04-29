package com.insightagent.ai;

import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import reactor.core.publisher.Flux;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class LocalRagChatModel implements ChatModel {
    private static final Pattern CONTEXT_PATTERN = Pattern.compile("\\[(\\d+)]\\s+source=.*?\\n([\\s\\S]*?)(?=\\n\\[\\d+]\\s+source=|\\nQUESTION:|$)");

    @Override
    public ChatResponse call(Prompt prompt) {
        String promptText = prompt.getInstructions().stream()
                .map(Message::getText)
                .collect(Collectors.joining("\n"));
        String answer = synthesize(promptText);
        return new ChatResponse(List.of(new Generation(new AssistantMessage(answer))));
    }

    @Override
    public Flux<ChatResponse> stream(Prompt prompt) {
        return Flux.just(call(prompt));
    }

    private String synthesize(String promptText) {
        if (promptText.contains("NO_RELEVANT_CONTEXT=true")) {
            return "无法基于现有知识库资料回答该问题。请补充相关文档后再尝试。";
        }
        List<String> evidence = new ArrayList<>();
        Matcher matcher = CONTEXT_PATTERN.matcher(promptText);
        while (matcher.find() && evidence.size() < 3) {
            String index = matcher.group(1);
            String content = matcher.group(2).replaceAll("\\s+", " ").trim();
            if (!content.isBlank()) {
                int end = Math.min(180, content.length());
                evidence.add(content.substring(0, end) + " [" + index + "]");
            }
        }
        if (evidence.isEmpty()) {
            return "无法基于现有知识库资料回答该问题。请补充相关文档后再尝试。";
        }
        return "基于检索到的知识库片段，结论如下："
                + String.join("；", evidence)
                + "。";
    }
}

