package com.insightagent.controller;

import com.insightagent.common.ApiResponse;
import com.insightagent.domain.EvalDataset;
import com.insightagent.domain.EvalRun;
import com.insightagent.dto.EvalDtos;
import com.insightagent.security.SecurityUtils;
import com.insightagent.service.EvalService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/evals")
public class EvalController {
    private final EvalService evalService;

    public EvalController(EvalService evalService) {
        this.evalService = evalService;
    }

    @PostMapping("/datasets")
    public ApiResponse<EvalDataset> addDataset(@Valid @RequestBody EvalDtos.EvalDatasetRequest request,
                                               Authentication authentication) {
        return ApiResponse.created(evalService.addDataset(request, SecurityUtils.principal(authentication)));
    }

    @GetMapping("/datasets")
    public ApiResponse<List<EvalDataset>> listDatasets(@RequestParam UUID knowledgeBaseId,
                                                       Authentication authentication) {
        return ApiResponse.ok(evalService.listDatasets(knowledgeBaseId, SecurityUtils.principal(authentication)));
    }

    @PostMapping("/runs")
    public ApiResponse<EvalDtos.EvalSummary> run(@Valid @RequestBody EvalDtos.RunEvalRequest request,
                                                 Authentication authentication) {
        return ApiResponse.ok(evalService.run(request.knowledgeBaseId(), SecurityUtils.principal(authentication)));
    }

    @GetMapping("/runs")
    public ApiResponse<List<EvalRun>> listRuns(@RequestParam UUID knowledgeBaseId,
                                               Authentication authentication) {
        return ApiResponse.ok(evalService.listRuns(knowledgeBaseId, SecurityUtils.principal(authentication)));
    }
}

