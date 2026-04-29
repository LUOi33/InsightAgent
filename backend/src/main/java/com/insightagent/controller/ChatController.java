package com.insightagent.controller;

import com.insightagent.common.ApiResponse;
import com.insightagent.dto.ChatDtos;
import com.insightagent.security.SecurityUtils;
import com.insightagent.service.ChatService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/api/chat")
public class ChatController {
    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping
    public ApiResponse<ChatDtos.ChatResult> chat(@Valid @RequestBody ChatDtos.ChatRequest request,
                                                 Authentication authentication) {
        return ApiResponse.ok(chatService.ask(request, SecurityUtils.principal(authentication)));
    }

    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@Valid @RequestBody ChatDtos.ChatRequest request,
                             Authentication authentication) {
        var principal = SecurityUtils.principal(authentication);
        SseEmitter emitter = new SseEmitter(120_000L);
        CompletableFuture.runAsync(() -> {
            try {
                ChatDtos.ChatResult result = chatService.ask(request, principal);
                for (String token : result.answer().split("(?<=\\s)|(?=。)")) {
                    if (!token.isBlank()) {
                        emitter.send(SseEmitter.event().name("chunk").data(token));
                    }
                }
                emitter.send(SseEmitter.event().name("done").data(result));
                emitter.complete();
            } catch (IOException ex) {
                emitter.completeWithError(ex);
            } catch (RuntimeException ex) {
                try {
                    emitter.send(SseEmitter.event().name("error").data(ex.getMessage()));
                } catch (IOException ignored) {
                }
                emitter.completeWithError(ex);
            }
        });
        return emitter;
    }

    @GetMapping("/conversations")
    public ApiResponse<?> conversations(Authentication authentication) {
        return ApiResponse.ok(chatService.listConversations(SecurityUtils.principal(authentication)));
    }

    @GetMapping("/conversations/{conversationId}/messages")
    public ApiResponse<?> messages(@PathVariable UUID conversationId, Authentication authentication) {
        return ApiResponse.ok(chatService.listMessages(conversationId, SecurityUtils.principal(authentication)));
    }
}

