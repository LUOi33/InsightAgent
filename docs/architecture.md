# 架构说明

InsightAgent 采用典型的 Spring Boot 分层架构，前端提供面向业务用户和技术面试展示的 React 控制台。

```mermaid
flowchart TB
  subgraph Frontend
    React[React + TypeScript + Ant Design]
  end

  subgraph Backend
    Controller[controller 控制层]
    Service[service 业务层]
    Repository[repository 数据访问层]
    Security[Spring Security + JWT]
    AI[Spring AI ChatModel / EmbeddingModel]
    MCP[Spring AI MCP ToolCallbackProvider]
    Metrics[Actuator + Micrometer]
  end

  subgraph Data
    Postgres[(PostgreSQL 16 + pgvector)]
    Redis[(Redis)]
  end

  React --> Controller
  Controller --> Security
  Controller --> Service
  Service --> Repository
  Service --> AI
  Service --> MCP
  Service --> Metrics
  Repository --> Postgres
  Service --> Redis
```

## 后端包结构

- `controller`：REST 接口和 SSE 流式接口。
- `service`：认证、知识库、文档、RAG、工具调用和评测等业务流程。
- `repository`：基于 JDBC 的数据访问层，SQL 显式可控。
- `domain`：不可变领域对象和枚举。
- `dto`：请求与响应契约。
- `config`：AI、OpenAPI 和配置属性。
- `security`：JWT Filter、用户主体和角色处理。

## 数据模型

核心表包括：

- `app_user`
- `knowledge_base`
- `document`
- `document_chunk`
- `conversation`
- `message`
- `tool_call_log`
- `eval_dataset`
- `eval_run`
- `eval_sample_result`
- `model_call_log`

向量存储在 `document_chunk.embedding vector(384)`，并使用 HNSW cosine 索引提升相似度检索性能。

## 运行时设计

默认 `EmbeddingModel` 和 `ChatModel` 是本地确定性实现。这样可以在面试、CI、离线环境中稳定运行，不依赖真实模型 API Key。

生产环境可以替换为真实模型 Provider，例如 OpenAI、Azure OpenAI、本地模型网关或企业内部模型服务。业务层只依赖 Spring AI 抽象接口，因此替换成本较低。

