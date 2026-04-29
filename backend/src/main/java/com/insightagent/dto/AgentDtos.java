package com.insightagent.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Map;

public final class AgentDtos {
    private AgentDtos() {
    }

    public record ToolInvokeRequest(
            @NotBlank String toolName,
            @NotNull Map<String, Object> arguments
    ) {
    }

    public record CustomerInfo(String customerId, String name, String tier, String accountManager, String riskFlag) {
    }

    public record OrderStatus(String orderNo, String status, String eta, String currentLocation) {
    }

    public record SupportTicket(String ticketId, String summary, String priority, String status) {
    }

    public record RefundQuote(String orderNo, double paidAmount, double refundableAmount, String policy) {
    }

    public record TicketInput(@NotBlank @Size(max = 240) String summary, @NotBlank String priority) {
    }
}

