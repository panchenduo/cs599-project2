# Ragent AI 架构说明

## 1. 项目定位

Ragent AI 是一个企业知识库 Agentic RAG 增强问答系统，对应《企业级应用软件设计与开发》期末大作业的方向一：Agentic AI 原生开发。系统面向企业内部制度、业务规范、IT 支持、财务和人事等知识问答场景，目标是让用户用自然语言获得有依据、可追踪、可扩展的知识问答结果。

与普通 RAG Demo 相比，本项目强调 Agentic 工作流：

- 先理解问题，再决定是否检索知识库或调用工具。
- 检索前进行会话记忆加载、问题改写和多子问题拆分。
- 通过意图树把问题映射到知识库 Collection 或 MCP 工具。
- 将向量检索、重排序、MCP 工具结果和 Prompt 组装串成可观测链路。
- 用 Trace 保存每次问答的关键节点，支持后台查看和后续评估。

## 2. 课程要求匹配分析

方向一要求至少覆盖 4 项核心技术要素。本项目当前覆盖情况如下：

| 核心技术要素 | 项目覆盖情况 |
| --- | --- |
| SDD 规格驱动开发 | 通过 README、architecture、报告中的 Product Spec、Architecture Spec、API Spec 初稿描述需求、架构与接口契约 |
| 工具使用 / Function Calling / MCP 协议 | `mcp-server` 提供 MCP 工具服务，主应用按意图调用工具并把结果纳入回答 |
| 记忆机制 | `ConversationMemoryService` 保存会话历史，支持摘要和上下文窗口压缩；向量库保存知识片段 |
| 状态管理与多步骤推理 | `StreamChatPipeline` 串联记忆、改写、意图、检索、工具、Prompt 和流式生成 |
| 多智能体协作 | 当前不是完整多 Agent 编队，但知识库 Agent、MCP 工具 Agent、模型路由组件已具备分工基础 |
| 可观测性与评估 | `RagTrace` 记录链路信息，`rag/eval` 提供评估入口，前端支持 Trace 查看 |

因此，将当前项目作为“方向一：Agentic AI 原生开发”下的“RAG 增强问答系统”是合理的。它不仅满足 RAG 方向，还包含 MCP、记忆、可观测性和生产级错误处理等加分点。

## 3. 代码目录映射

课程示例目录写作 `src/`，本仓库采用 Maven 多模块结构。当前源代码职责如下：

```text
ragent/
├── bootstrap/       # Spring Boot 主应用，业务入口和 RAG 核心链路
├── framework/       # 通用框架能力
├── infra-ai/        # LLM、Embedding、Rerank、模型路由
├── mcp-server/      # MCP 工具服务示例
├── frontend/        # React 管理端和问答端
├── resources/       # 数据库、Docker、示例知识库文档
├── docs/            # 课程文档和项目文档
└── assets/          # 架构图和页面截图
```

如果需要完全匹配课程示例结构，可在最终提交前迁移为：

```text
src/
├── backend/
│   ├── bootstrap/
│   ├── framework/
│   ├── infra-ai/
│   └── mcp-server/
└── frontend/
```

但迁移会影响 Maven `<modules>`、前端路径、README 启动命令和文档引用。当前阶段建议优先保留可运行结构，并在 README 中说明课程 `src/` 与本仓库源码模块的对应关系。

## 4. 总体架构

```mermaid
flowchart LR
    User["用户"] --> Web["React 前端"]
    Admin["管理员"] --> Web
    Web --> Api["bootstrap REST/SSE API"]
    Api --> Auth["认证与权限 Sa-Token"]
    Api --> KB["知识库管理"]
    Api --> Rag["RAG Agent Pipeline"]
    KB --> Ingestion["文档摄取流水线"]
    Ingestion --> Parser["Parser / Chunker / Enricher"]
    Parser --> VectorStore["Milvus 或 PostgreSQL pgvector"]
    Rag --> Memory["会话记忆"]
    Rag --> Intent["意图识别与问题改写"]
    Intent --> Retriever["多通道检索与 Rerank"]
    Retriever --> VectorStore
    Intent --> McpClient["MCP 工具调用"]
    McpClient --> McpServer["mcp-server 工具服务"]
    Rag --> Prompt["Prompt 组装"]
    Prompt --> LLM["LLM / Embedding / Rerank Provider"]
    Rag --> Trace["RAG Trace 可观测性"]
    Trace --> AdminView["后台 Trace 页面"]
```

## 5. Agentic RAG 问答流程

```mermaid
sequenceDiagram
    participant U as 用户
    participant F as 前端
    participant P as StreamChatPipeline
    participant M as Memory
    participant I as Intent Resolver
    participant R as Retrieval Engine
    participant T as MCP Tools
    participant L as LLM Service
    participant X as Trace

    U->>F: 输入问题
    F->>P: SSE 问答请求
    P->>M: 加载历史与摘要
    P->>L: 问题改写和子问题拆分
    P->>I: 意图识别
    I-->>P: KB/MCP/SYSTEM 意图
    P->>R: 按意图检索知识片段
    R-->>P: 证据片段和相关分数
    P->>T: 调用 MCP 工具
    T-->>P: 工具结果
    P->>L: 组装 Prompt 并流式生成
    L-->>F: SSE Token 流
    P->>X: 写入链路 Trace
    F-->>U: 展示回答、引用与状态
```

## 6. 文档摄取与索引流程

```mermaid
flowchart TD
    Source["本地文件 / URL / S3 / 飞书等来源"] --> Fetcher["FetcherNode"]
    Fetcher --> Parser["ParserNode - Tika / Markdown / Text"]
    Parser --> Chunker["ChunkerNode - 固定长度或结构感知分块"]
    Chunker --> Enhancer["EnhancerNode - 摘要/标题/清洗增强"]
    Enhancer --> Enricher["EnricherNode - 元数据与意图增强"]
    Enricher --> Indexer["IndexerNode - Embedding + Index"]
    Indexer --> Pg["PostgreSQL pgvector"]
    Indexer --> Milvus["Milvus"]
    Indexer --> Log["摄取任务日志"]
```

## 7. 核心模块设计

### 7.1 bootstrap

`bootstrap` 是主应用模块，包含：

- `rag/controller`: 问答、会话、反馈、Trace、设置等 REST/SSE 接口。
- `rag/service`: 问答服务、会话服务、反馈服务、Trace 查询服务。
- `rag/core/rewrite`: 查询标准化、改写和子问题拆分。
- `rag/core/intent`: 意图树、意图分类、KB/MCP/SYSTEM 分流。
- `rag/core/retrieve`: Milvus、pgvector、多通道检索与结果后处理。
- `rag/core/memory`: 会话窗口、摘要、历史消息存储。
- `rag/core/prompt`: Prompt 模板选择和上下文组装。
- `rag/trace`: RAG 链路记录和后台可观测性。
- `ingestion`: 文档摄取流水线和任务调度。
- `knowledge`: 知识库、文档、分块和调度管理。

### 7.2 infra-ai

`infra-ai` 封装模型调用差异：

- `ChatClient`: OpenAI-compatible 流式对话抽象。
- `EmbeddingClient`: 文本向量化抽象。
- `RerankClient`: 检索结果重排序抽象。
- `RoutingLLMService` / `RoutingEmbeddingService` / `RoutingRerankService`: 按模型可用性和优先级路由。
- `ModelHealthStore`: 记录模型失败次数、熔断状态和恢复窗口。

### 7.3 mcp-server

`mcp-server` 是独立 MCP 工具服务，提供可被主应用调用的工具能力：

- 员工信息查询
- 权限校验
- 销售数据查询
- 工单查询
- 天气查询

这些工具用于证明系统不只是知识库检索，也能通过 Agentic 工具调用解决动态业务问题。

### 7.4 frontend

`frontend` 提供用户和管理员界面：

- 用户问答页
- 知识库和文档管理
- 文档摄取和数据集管理
- 模型配置和系统设置
- RAG Trace 详情页
- 主题和登录认证

## 8. 数据流设计

### 8.1 知识数据流

1. 管理员上传或配置文档来源。
2. 文档摄取流水线抓取原文。
3. Parser 抽取纯文本与结构。
4. Chunker 生成知识片段。
5. Enhancer/Enricher 补充摘要、关键词、意图和元数据。
6. Embedding 服务生成向量。
7. Indexer 写入 pgvector 或 Milvus，同时保存文档和分块元数据。

### 8.2 问答数据流

1. 用户提交问题。
2. 系统加载会话记忆和摘要。
3. LLM 改写问题并拆分子问题。
4. 意图识别将问题映射到 KB、MCP 或 SYSTEM 类型。
5. KB 类型走向量检索和 Rerank。
6. MCP 类型走工具参数抽取和工具调用。
7. Prompt 组装证据、工具结果、历史上下文和用户问题。
8. LLM 通过 SSE 流式输出答案。
9. Trace 记录每个阶段的输入、输出、耗时和异常。

## 9. API Spec 初稿

| 接口 | 方法 | 说明 |
| --- | --- | --- |
| `/api/ragent/rag/chat/stream` | POST | 发起 RAG 流式问答 |
| `/api/ragent/conversations` | GET/POST | 查询或创建会话 |
| `/api/ragent/knowledge/bases` | GET/POST/PUT/DELETE | 管理知识库 |
| `/api/ragent/knowledge/documents` | GET/POST/PUT/DELETE | 管理知识文档 |
| `/api/ragent/ingestion/pipelines` | GET/POST/PUT | 管理摄取流水线 |
| `/api/ragent/rag/traces` | GET | 查询 RAG Trace |
| `/api/ragent/rag/settings` | GET/PUT | 管理 RAG 参数 |

具体路径以 Controller 注解和前端 `frontend/src/services/` 调用为准。

## 10. 非功能设计

- 安全性：API Key 使用环境变量注入；认证使用 Sa-Token；上传接口有大小限制和限流。
- 可靠性：模型路由支持失败统计和临时熔断；Rerank 可降级为 noop。
- 可观测性：Trace 记录链路；后台支持查看执行详情。
- 可扩展性：新增模型供应商只需实现 Client；新增工具可在 MCP Server 扩展 Executor；新增检索通道可实现 SearchChannel。
- 性能：摄取任务异步化，问答链路使用 SSE 流式返回，检索可按子问题并行执行。

## 11. 后续计划

- 补充课程报告中的真实学号、姓名、截图和测试数据。
- 为核心链路增加 Benchmark 问题集和自动化评估指标。
- 完善 Docker Compose 一键启动体验。
- 将 MCP 工具调用扩展为更完整的 ReAct 风格计划-执行-观察循环。
- 根据最终提交要求决定是否迁移到顶层 `src/` 目录结构。
