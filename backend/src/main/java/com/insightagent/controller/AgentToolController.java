package com.insightagent.controller;

import com.insightagent.common.ApiResponse;
import com.insightagent.domain.ToolCallLog;
import com.insightagent.dto.AgentDtos;
import com.insightagent.repository.ToolCallLogRepository;
import com.insightagent.security.SecurityUtils;
import com.insightagent.service.EnterpriseToolService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/agent")
public class AgentToolController {
    private final EnterpriseToolService toolService;
    private final ToolCallLogRepository logRepository;

    public AgentToolController(EnterpriseToolService toolService, ToolCallLogRepository logRepository) {
        this.toolService = toolService;
        this.logRepository = logRepository;
    }

    @PostMapping("/tools/invoke")
    public ApiResponse<Object> invoke(@Valid @RequestBody AgentDtos.ToolInvokeRequest request,
                                      Authentication authentication) {
        Object result = toolService.invoke(request.toolName(), request.arguments(),
                SecurityUtils.principal(authentication).id());
        return ApiResponse.ok(result);
    }

    @GetMapping("/tool-logs")
    public ApiResponse<List<ToolCallLog>> logs(@RequestParam(defaultValue = "100") int limit) {
        return ApiResponse.ok(logRepository.listRecent(Math.min(limit, 500)));
    }
}

