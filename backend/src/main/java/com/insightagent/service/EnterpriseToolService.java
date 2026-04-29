package com.insightagent.service;

import com.insightagent.common.AppException;
import com.insightagent.domain.ToolCallLog;
import com.insightagent.dto.AgentDtos;
import com.insightagent.repository.ToolCallLogRepository;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class EnterpriseToolService {
    private static final Pattern SAFE_ID = Pattern.compile("[A-Za-z0-9_-]{3,40}");
    private static final Pattern SAFE_ORDER = Pattern.compile("[A-Z0-9-]{6,40}");
    private final ToolCallLogRepository logRepository;

    public EnterpriseToolService(ToolCallLogRepository logRepository) {
        this.logRepository = logRepository;
    }

    @Tool(description = "Get enterprise customer profile by customerId. customerId must be an alphanumeric safe id.")
    public AgentDtos.CustomerInfo getCustomerInfo(@ToolParam(description = "Customer id, for example CUST-1001") String customerId) {
        return withLog("getCustomerInfo", Map.of("customerId", customerId), null, () -> customerInfo(customerId));
    }

    @Tool(description = "Query order fulfillment status by order number.")
    public AgentDtos.OrderStatus queryOrderStatus(@ToolParam(description = "Order number, for example ORD-2026-0001") String orderNo) {
        return withLog("queryOrderStatus", Map.of("orderNo", orderNo), null, () -> orderStatus(orderNo));
    }

    @Tool(description = "Create a support ticket. Priority must be LOW, MEDIUM, HIGH or URGENT.")
    public AgentDtos.SupportTicket createSupportTicket(@ToolParam(description = "Ticket summary") String summary,
                                                       @ToolParam(description = "Priority: LOW, MEDIUM, HIGH, URGENT") String priority) {
        return withLog("createSupportTicket", Map.of("summary", summary, "priority", priority), null,
                () -> supportTicket(summary, priority));
    }

    @Tool(description = "Calculate refundable amount for an order according to the simulated refund policy.")
    public AgentDtos.RefundQuote calculateRefundAmount(@ToolParam(description = "Order number") String orderNo) {
        return withLog("calculateRefundAmount", Map.of("orderNo", orderNo), null, () -> refundQuote(orderNo));
    }

    public Object invoke(String toolName, Map<String, Object> arguments, UUID userId) {
        return switch (toolName) {
            case "getCustomerInfo" -> withLog(toolName, arguments, userId,
                    () -> customerInfo(required(arguments, "customerId")));
            case "queryOrderStatus" -> withLog(toolName, arguments, userId,
                    () -> orderStatus(required(arguments, "orderNo")));
            case "createSupportTicket" -> withLog(toolName, arguments, userId,
                    () -> supportTicket(required(arguments, "summary"), required(arguments, "priority")));
            case "calculateRefundAmount" -> withLog(toolName, arguments, userId,
                    () -> refundQuote(required(arguments, "orderNo")));
            default -> throw AppException.badRequest("Unknown tool: " + toolName);
        };
    }

    private AgentDtos.CustomerInfo customerInfo(String customerId) {
        validate(customerId, SAFE_ID, "Invalid customerId");
        return switch (customerId) {
            case "CUST-1001" -> new AgentDtos.CustomerInfo(customerId, "Acme Retail", "PLATINUM", "Nora Chen", "NONE");
            case "CUST-2002" -> new AgentDtos.CustomerInfo(customerId, "Northwind Manufacturing", "GOLD", "Miles Xu", "PAYMENT_DELAY");
            default -> new AgentDtos.CustomerInfo(customerId, "Sandbox Customer", "STANDARD", "AI Desk", "NONE");
        };
    }

    private AgentDtos.OrderStatus orderStatus(String orderNo) {
        validate(orderNo, SAFE_ORDER, "Invalid orderNo");
        return switch (orderNo) {
            case "ORD-2026-0001" -> new AgentDtos.OrderStatus(orderNo, "IN_TRANSIT", "2026-05-03", "Shanghai Hub");
            case "ORD-2026-0002" -> new AgentDtos.OrderStatus(orderNo, "DELIVERED", "2026-04-27", "Customer Site");
            default -> new AgentDtos.OrderStatus(orderNo, "PROCESSING", "2026-05-08", "Fulfillment Center");
        };
    }

    private AgentDtos.SupportTicket supportTicket(String summary, String priority) {
        if (summary == null || summary.isBlank() || summary.length() > 240) {
            throw AppException.badRequest("Invalid ticket summary");
        }
        String normalizedPriority = priority == null ? "" : priority.toUpperCase(java.util.Locale.ROOT);
        if (!java.util.Set.of("LOW", "MEDIUM", "HIGH", "URGENT").contains(normalizedPriority)) {
            throw AppException.badRequest("Invalid priority");
        }
        String id = "TCK-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(java.util.Locale.ROOT);
        return new AgentDtos.SupportTicket(id, summary, normalizedPriority, "OPEN");
    }

    private AgentDtos.RefundQuote refundQuote(String orderNo) {
        validate(orderNo, SAFE_ORDER, "Invalid orderNo");
        double paid = orderNo.endsWith("0002") ? 1280.00 : 860.00;
        double refund = orderNo.endsWith("0002") ? paid * 0.85 : paid * 0.6;
        return new AgentDtos.RefundQuote(orderNo, paid, Math.round(refund * 100.0) / 100.0, "Simulated policy: shipped orders refund 60%, delivered orders refund 85% when within SLA.");
    }

    private void validate(String value, Pattern pattern, String message) {
        if (value == null || !pattern.matcher(value).matches()) {
            throw AppException.badRequest(message);
        }
    }

    private String required(Map<String, Object> arguments, String key) {
        Object value = arguments.get(key);
        if (value == null || value.toString().isBlank()) {
            throw AppException.badRequest("Missing argument: " + key);
        }
        return value.toString();
    }

    private <T> T withLog(String toolName, Map<String, Object> args, UUID userId, ToolAction<T> action) {
        Instant started = Instant.now();
        try {
            T result = action.run();
            logRepository.save(new ToolCallLog(UUID.randomUUID(), toolName, args,
                    Map.of("value", result), true, null,
                    Duration.between(started, Instant.now()).toMillis(), userId, Instant.now()));
            return result;
        } catch (RuntimeException ex) {
            logRepository.save(new ToolCallLog(UUID.randomUUID(), toolName, args, Map.of(),
                    false, ex.getMessage(), Duration.between(started, Instant.now()).toMillis(),
                    userId, Instant.now()));
            throw ex;
        }
    }

    @FunctionalInterface
    private interface ToolAction<T> {
        T run();
    }
}

