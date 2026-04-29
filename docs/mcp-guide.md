# MCP 接入指南

InsightAgent 通过 Spring AI MCP WebMVC SSE transport 将企业工具暴露为 MCP tools。

## 可用工具

- `getCustomerInfo(customerId)`
- `queryOrderStatus(orderNo)`
- `createSupportTicket(summary, priority)`
- `calculateRefundAmount(orderNo)`

工具参数均有校验：

- 客户 ID：只允许安全的字母、数字、`_`、`-`
- 订单号：只允许大写字母、数字和 `-`
- 工单摘要：不能为空，最长 240 个字符
- 优先级：只允许 `LOW`、`MEDIUM`、`HIGH`、`URGENT`

所有工具调用都会写入 `tool_call_log`，方便审计和前端展示。

## 端点

Spring AI MCP WebMVC 默认端点：

- SSE 端点：`http://localhost:8080/sse`
- 客户端消息端点：`http://localhost:8080/mcp/message`

Docker 前端只代理业务 API。MCP 客户端建议直接连接后端 `8080` 端口。

## MCP 客户端配置示例

对于支持 SSE MCP Server 的客户端，可参考：

```json
{
  "mcpServers": {
    "insight-agent": {
      "transport": "sse",
      "url": "http://localhost:8080/sse"
    }
  }
}
```

不同 MCP 客户端的配置字段可能不同。如果客户端要求填写 message endpoint，请使用：

```text
http://localhost:8080/mcp/message
```

## 实现说明

`EnterpriseToolService` 使用 Spring AI `@Tool` 注解声明工具方法。`AiConfig` 通过 `MethodToolCallbackProvider` 注册工具对象，Spring AI MCP starter 会将这些工具暴露给 MCP 客户端。

参考文档：

https://docs.spring.io/spring-ai/reference/api/mcp/mcp-stdio-sse-server-boot-starter-docs.html

