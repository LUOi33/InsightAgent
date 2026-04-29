# RAG 设计

## 处理流程

1. 用户上传文档。
2. 保存文档 metadata，初始状态为 `UPLOADED`。
3. PDF 使用 PDFBox 解析，TXT 和 Markdown 使用 UTF-8 解码。
4. 文本按固定窗口和重叠区切分为 chunk。
5. 估算每个 chunk 的 token 数量。
6. 通过 Spring AI `EmbeddingModel` 生成向量。
7. 将 chunk 和 embedding 写入 PostgreSQL pgvector。
8. 提问时按 `knowledgeBaseId` 做向量检索。
9. 将对话历史和带引用编号的上下文注入 prompt。
10. 通过 Spring AI `ChatModel` 生成回答。
11. 保存用户消息、助手消息、引用、token 估算和模型调用日志。

## 约束与引用

Prompt 明确要求模型只能基于检索上下文回答，并为事实性内容添加 `[1]`、`[2]` 等引用标记。

如果没有检索到片段，或检索片段与问题没有明显关键词重叠，服务会在 prompt 中设置：

```text
NO_RELEVANT_CONTEXT=true
```

默认本地模型会返回“无法基于现有知识库资料回答”的安全回答，避免编造。

## 多轮上下文

系统只注入最近 `insight.rag.max-history-messages` 条消息，默认值为 `8`。这样可以保留基本多轮上下文，同时避免 prompt 无限增长。

## 向量检索 SQL

```sql
SELECT *, 1 - (embedding <=> ?::vector) AS score
FROM document_chunk
WHERE knowledge_base_id = ?
ORDER BY embedding <=> ?::vector
LIMIT ?
```

向量索引：

```sql
CREATE INDEX idx_document_chunk_embedding
ON document_chunk USING hnsw (embedding vector_cosine_ops);
```

## 模型替换

当前默认模型是本地确定性实现，便于离线演示和自动化测试。接入真实大模型时，可以：

1. 添加对应 Spring AI provider starter。
2. 配置真实模型 API Key 或网关地址。
3. 替换 `AiConfig` 中的 `EmbeddingModel` 和 `ChatModel` Bean。

业务层只依赖 Spring AI 抽象，因此无需重写 RAG 主流程。

