# 评测模块说明

评测模块用于维护轻量级 RAG Eval Dataset，并对指定知识库运行可重复的检索与回答质量检查。

## 数据集字段

- `question`：评测问题。
- `expectedAnswer`：期望答案，用于人工参考。
- `expectedCitationKeywords`：期望在回答或检索片段中命中的关键词。
- `knowledgeBaseId`：所属知识库。

## 单条样本输出

每条样本结果包含：

- 检索到的 chunks
- 模型回答
- 是否包含 `[1]` 这类引用标记
- 关键词命中结果
- 执行耗时，单位毫秒

## 总体指标

每次评测运行会输出：

- `citationRate`：包含引用的样本比例。
- `keywordHitRate`：关键词命中率。
- `avgLatencyMs`：平均耗时。

## API 流程

1. 使用 `POST /api/evals/datasets` 添加评测样本。
2. 使用 `POST /api/evals/runs` 运行评测。
3. 在接口返回结果或前端 Eval 页面查看评测详情。

## 前端展示

Eval 页面支持：

- 选择知识库。
- 新增评测样本。
- 查看样本列表。
- 一键运行评测。
- 展示 citation rate、keyword hit rate、平均耗时。
- 查看每条样本的回答、引用情况和耗时。

## 设计边界

当前评测模块强调透明和可解释，适合作为作品集项目、回归检查和面试展示。它不是完整的 LLM-as-judge 系统，也不替代人工评审。

后续可以扩展：

- 引入 LLM-as-judge。
- 支持多模型对比。
- 保存 prompt 与检索配置快照。
- 输出 CSV 或 HTML 报告。

