# API 说明

所有业务 API 默认返回统一结构：

```json
{
  "success": true,
  "data": {},
  "message": "OK",
  "timestamp": "2026-04-29T00:00:00Z"
}
```

除认证接口、Swagger、健康检查和 MCP 端点外，业务接口都需要携带 JWT：

```http
Authorization: Bearer <jwt>
```

## 认证

- `POST /api/auth/register`
- `POST /api/auth/login`

请求示例：

```json
{
  "username": "admin",
  "password": "password123"
}
```

返回内容包含 JWT 和当前用户信息。第一个注册用户会成为 `ADMIN`，后续用户为 `USER`。

## 知识库

- `POST /api/knowledge-bases`
- `GET /api/knowledge-bases`
- `GET /api/knowledge-bases/{id}`
- `PUT /api/knowledge-bases/{id}`
- `DELETE /api/knowledge-bases/{id}`

请求示例：

```json
{
  "name": "Support Runbooks",
  "description": "Internal support policies and procedures"
}
```

普通用户只能访问自己创建的知识库，管理员可以访问全部知识库。

## 文档

- `POST /api/knowledge-bases/{knowledgeBaseId}/documents`
- `GET /api/knowledge-bases/{knowledgeBaseId}/documents`

上传接口使用 `multipart/form-data`，文件字段名为 `file`。支持格式：

- PDF
- TXT
- Markdown

文档状态：

- `UPLOADED`
- `PARSING`
- `EMBEDDED`
- `FAILED`

## Chat / RAG

- `POST /api/chat`
- `POST /api/chat/stream`
- `GET /api/chat/conversations`
- `GET /api/chat/conversations/{conversationId}/messages`

请求示例：

```json
{
  "conversationId": null,
  "knowledgeBaseId": "uuid",
  "question": "How is refund amount calculated?",
  "topK": 5
}
```

`/api/chat/stream` 返回 SSE 事件：

- `chunk`：增量文本
- `done`：完整 `ChatResult`
- `error`：错误消息

回答中会包含 `[1]`、`[2]` 等引用标记，右侧引用面板可查看对应检索片段。

## Agent 工具

- `POST /api/agent/tools/invoke`
- `GET /api/agent/tool-logs`

请求示例：

```json
{
  "toolName": "queryOrderStatus",
  "arguments": {
    "orderNo": "ORD-2026-0001"
  }
}
```

可用工具：

- `getCustomerInfo(customerId)`
- `queryOrderStatus(orderNo)`
- `createSupportTicket(summary, priority)`
- `calculateRefundAmount(orderNo)`

所有工具调用都会写入 `tool_call_log`。

## 评测

- `POST /api/evals/datasets`
- `GET /api/evals/datasets?knowledgeBaseId=<uuid>`
- `POST /api/evals/runs`
- `GET /api/evals/runs?knowledgeBaseId=<uuid>`

评测输出包含每条样本的回答、检索片段、引用情况、关键词命中情况和耗时，以及整体指标。

## 可观测性

- `GET /api/observability/model-logs`
- `GET /api/observability/tool-logs`
- `GET /api/observability/metrics`
- `GET /actuator/health`
- `GET /actuator/prometheus`

默认不记录完整 prompt。开发环境可通过 `INSIGHT_AI_LOG_PROMPTS=true` 开启。

