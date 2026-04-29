package com.insightagent;

import com.insightagent.common.AppException;
import com.insightagent.dto.AgentDtos;
import com.insightagent.repository.ToolCallLogRepository;
import com.insightagent.service.EnterpriseToolService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class EnterpriseToolServiceTest {
    private EnterpriseToolService service;

    @BeforeEach
    void setUp() {
        ToolCallLogRepository repository = mock(ToolCallLogRepository.class);
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        service = new EnterpriseToolService(repository);
    }

    @Test
    void returnsKnownCustomerInfo() {
        AgentDtos.CustomerInfo info = service.getCustomerInfo("CUST-1001");
        assertThat(info.tier()).isEqualTo("PLATINUM");
    }

    @Test
    void queriesKnownOrderStatus() {
        assertThat(service.queryOrderStatus("ORD-2026-0001").status()).isEqualTo("IN_TRANSIT");
    }

    @Test
    void createsSupportTicketWithPriorityValidation() {
        assertThat(service.createSupportTicket("Need help", "high").priority()).isEqualTo("HIGH");
    }

    @Test
    void calculatesRefundAmount() {
        assertThat(service.calculateRefundAmount("ORD-2026-0002").refundableAmount()).isEqualTo(1088.0);
    }

    @Test
    void rejectsUnsafeCustomerId() {
        assertThatThrownBy(() -> service.getCustomerInfo("../etc/passwd")).isInstanceOf(AppException.class);
    }

    @Test
    void invokesByToolName() {
        Object result = service.invoke("queryOrderStatus", Map.of("orderNo", "ORD-2026-0001"), null);
        assertThat(result).isInstanceOf(AgentDtos.OrderStatus.class);
    }
}

