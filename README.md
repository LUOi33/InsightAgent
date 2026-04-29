# InsightAgent

InsightAgent 是一个企业级 AI 知识库与 Agent 平台，用于展示 Java 开发者向 AI 应用工程师转型所需的工程能力。它不是简单聊天 Demo，而是一个包含认证、知识库、文档解析、向量检索、RAG 引用、对话历史、Agent 工具、MCP、评测、可观测性、前端控制台、Docker Compose 和 CI 的完整项目。

## 技术栈

- Java 21、Spring Boot 3.5.x、Spring AI 1.1.5、Maven
- PostgreSQL 16 + pgvector、Redis、Flyway、JDBC
- Spring Security + JWT、Bean Validation、OpenAPI / Swagger
- Spring Boot Actuator、Micrometer、Prometheus registry
- React、TypeScript、Vite、Ant Design
- JUnit 5、Mockito、Testcontainers，使用 `pgvector/pgvector:pg16`
- Docker Compose、GitHub Actions

## 架构概览

```mermaid
flowchart LR
  UI[React 控制台] --> API[Spring Boot REST/SSE API]
  API --> Auth[JWT 安全认证]
  API --> KB[知识库服务]
  API --> RAG[RAG 服务]
  API --> Agent[企业工具服务]
  API --> Eval[评测服务]
  KB --> PG[(PostgreSQL + pgvector)]
  RAG --> Embed[Spring AI EmbeddingModel]
  RAG --> Chat[Spring AI ChatModel]
  Agent --> MCP[Spring AI MCP SSE Server]
  API --> Redis[(Redis)]
  API --> Metrics[Actuator + Micrometer]
```

默认 AI Bean 使用本地确定性 `EmbeddingModel` 和 `ChatModel` 实现，因此不配置外部 API Key 也可以完整运行、测试和演示。生产环境可以按需替换为 OpenAI、Azure OpenAI、本地模型等 Spring AI Provider。

## 快速启动

1. 复制环境变量示例：

```bash
cp .env.example .env
```

2. 启动完整系统：

```bash
docker compose up --build
```

3. 访问地址：

- 前端：http://localhost:5173
- 后端：http://localhost:8080
- Swagger UI：http://localhost:8080/swagger-ui.html
- 健康检查：http://localhost:8080/actuator/health
- MCP SSE 地址：http://localhost:8080/sse

第一个注册用户会自动成为 `ADMIN`，之后注册的用户为 `USER`。

## 本地开发

后端：

```bash
cd backend
mvn test
mvn spring-boot:run
```

前端：

```bash
cd frontend
npm install
npm run dev
```

如果 Maven 仍使用旧版本 JDK，请先把 `JAVA_HOME` 设置为 JDK 21。

## 核心使用流程

1. 注册或登录。
2. 创建知识库。
3. 上传 PDF、TXT 或 Markdown 文档。
4. 等待文档状态变为 `EMBEDDED`。
5. 在 Chat 页面提问，并查看回答引用与检索片段。
6. 调用模拟企业工具，或连接 MCP 客户端。
7. 创建评测样本并运行评测。
8. 查看模型调用日志、工具调用日志和系统指标。

## API 重点

- `POST /api/auth/register`、`POST /api/auth/login`
- `GET/POST/PUT/DELETE /api/knowledge-bases`
- `POST /api/knowledge-bases/{id}/documents`
- `POST /api/chat/stream`：SSE 流式 RAG 回答
- `GET /api/chat/conversations`
- `POST /api/agent/tools/invoke`
- `POST /api/evals/datasets`、`POST /api/evals/runs`
- `GET /api/observability/model-logs`、`GET /api/observability/metrics`

完整说明见 [docs/api.md](docs/api.md)。

## 截图占位

| 页面 | 占位路径 |
| --- | --- |
| 知识库列表 | `docs/screenshots/knowledge.png` |
| 文档上传 | `docs/screenshots/documents.png` |
| 带引用的 RAG 聊天 | `docs/screenshots/chat.png` |
| Eval 评测面板 | `docs/screenshots/eval.png` |
| 指标与日志 | `docs/screenshots/metrics.png` |

## 测试

后端包含 20+ 个测试，覆盖：

- 文档切分与 token 估算
- 确定性 embedding
- RAG prompt 构造
- 企业工具调用和参数校验
- JWT claim 往返解析
- 知识库权限校验
- 基于 Testcontainers 的 pgvector 写入与检索

`DocumentChunkRepositoryTest` 使用 `pgvector/pgvector:pg16`。当本地没有 Docker 时该测试会自动跳过；在 CI 或本地 Docker 可用时会随 `mvn test` 自动运行。

## AI 工程亮点

- RAG 回答基于检索片段生成，并要求使用 `[1]`、`[2]` 等格式引用来源。
- 如果知识库没有相关内容，系统会明确说明无法基于现有资料回答，避免编造。
- 默认不记录完整 prompt，可通过 `INSIGHT_AI_LOG_PROMPTS=true` 在开发环境开启。
- Agent 工具对客户 ID、订单号、工单优先级、摘要长度进行输入校验。
- MCP Server 通过 Spring AI MCP WebMVC SSE 暴露企业工具。
- 使用 Micrometer 记录模型调用、RAG 检索和 embedding 耗时。

## 文档

- [架构说明](docs/architecture.md)
- [API 说明](docs/api.md)
- [RAG 设计](docs/rag-design.md)
- [MCP 接入指南](docs/mcp-guide.md)
- [评测模块说明](docs/evaluation.md)

## 参考资料

- Spring AI MCP Server Boot Starter：https://docs.spring.io/spring-ai/reference/api/mcp/mcp-stdio-sse-server-boot-starter-docs.html
- Spring AI Reference：https://docs.spring.io/spring-ai/reference/
- Testcontainers：https://java.testcontainers.org/

