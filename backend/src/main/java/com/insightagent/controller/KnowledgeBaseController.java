package com.insightagent.controller;

import com.insightagent.common.ApiResponse;
import com.insightagent.domain.KnowledgeBase;
import com.insightagent.dto.KnowledgeBaseDtos;
import com.insightagent.security.SecurityUtils;
import com.insightagent.service.KnowledgeBaseService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/knowledge-bases")
public class KnowledgeBaseController {
    private final KnowledgeBaseService service;

    public KnowledgeBaseController(KnowledgeBaseService service) {
        this.service = service;
    }

    @PostMapping
    public ApiResponse<KnowledgeBase> create(@Valid @RequestBody KnowledgeBaseDtos.UpsertKnowledgeBaseRequest request,
                                             Authentication authentication) {
        return ApiResponse.created(service.create(request, SecurityUtils.principal(authentication)));
    }

    @GetMapping
    public ApiResponse<List<KnowledgeBase>> list(Authentication authentication) {
        return ApiResponse.ok(service.list(SecurityUtils.principal(authentication)));
    }

    @GetMapping("/{id}")
    public ApiResponse<KnowledgeBase> get(@PathVariable UUID id, Authentication authentication) {
        return ApiResponse.ok(service.get(id, SecurityUtils.principal(authentication)));
    }

    @PutMapping("/{id}")
    public ApiResponse<KnowledgeBase> update(@PathVariable UUID id,
                                             @Valid @RequestBody KnowledgeBaseDtos.UpsertKnowledgeBaseRequest request,
                                             Authentication authentication) {
        return ApiResponse.ok(service.update(id, request, SecurityUtils.principal(authentication)));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable UUID id, Authentication authentication) {
        service.delete(id, SecurityUtils.principal(authentication));
        return ApiResponse.ok();
    }
}

