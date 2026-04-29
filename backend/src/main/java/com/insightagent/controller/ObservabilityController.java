package com.insightagent.controller;

import com.insightagent.common.ApiResponse;
import com.insightagent.domain.ModelCallLog;
import com.insightagent.domain.ToolCallLog;
import com.insightagent.repository.ModelCallLogRepository;
import com.insightagent.repository.ToolCallLogRepository;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/observability")
public class ObservabilityController {
    private final ModelCallLogRepository modelCallLogRepository;
    private final ToolCallLogRepository toolCallLogRepository;
    private final MeterRegistry meterRegistry;

    public ObservabilityController(ModelCallLogRepository modelCallLogRepository,
                                   ToolCallLogRepository toolCallLogRepository,
                                   MeterRegistry meterRegistry) {
        this.modelCallLogRepository = modelCallLogRepository;
        this.toolCallLogRepository = toolCallLogRepository;
        this.meterRegistry = meterRegistry;
    }

    @GetMapping("/model-logs")
    public ApiResponse<List<ModelCallLog>> modelLogs(@RequestParam(defaultValue = "100") int limit) {
        return ApiResponse.ok(modelCallLogRepository.listRecent(Math.min(limit, 500)));
    }

    @GetMapping("/tool-logs")
    public ApiResponse<List<ToolCallLog>> toolLogs(@RequestParam(defaultValue = "100") int limit) {
        return ApiResponse.ok(toolCallLogRepository.listRecent(Math.min(limit, 500)));
    }

    @GetMapping("/metrics")
    public ApiResponse<Map<String, Object>> metrics() {
        List<String> names = meterRegistry.getMeters().stream()
                .map(meter -> meter.getId().getName())
                .distinct()
                .sorted(Comparator.naturalOrder())
                .toList();
        return ApiResponse.ok(Map.of(
                "meterCount", names.size(),
                "meters", names
        ));
    }
}

