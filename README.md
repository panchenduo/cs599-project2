# Ragent AI - Agentic RAG 增强问答系统

## 项目简介

Ragent AI 是一个面向企业知识库场景的 Agentic RAG 增强问答系统，用文档解析、向量检索、意图识别、MCP 工具调用和大模型生成能力，解决企业内部知识分散、检索低效、问答缺少依据和链路不可观测的问题。

## 方向

方向一：Agentic AI 原生开发

选题：RAG 增强问答系统

本项目从 AI Agent 原生能力出发设计问答闭环，而不是只做普通文档搜索。系统会先读取会话记忆并改写问题，再识别用户意图、按知识库或 MCP 工具分流，最后基于检索证据和工具结果生成可追踪的流式回答。

## 技术栈

- AI IDE: Trae CN / Codex 辅助开发
- 后端: Java 17, Spring Boot 3, Maven 多模块, MyBatis-Plus, Sa-Token
- 前端: React 18, TypeScript, Vite, Tailwind CSS, Zustand, Axios
- LLM: 通义千问/百炼 API, SiliconFlow API, AIHubMix OpenAI-compatible API
- RAG: Query Rewrite, Intent Classification, Embedding, Vector Search, Rerank, Prompt Template, SSE 流式回答
- Agentic 能力: MCP 协议, Function Calling 风格工具调用, 多步骤推理链路, 会话记忆, Trace 可观测性
- 基础设施: PostgreSQL + pgvector, Milvus, Redis, RocketMQ, Docker Compose
- 文档解析: Apache Tika, Markdown/Text/PDF/DOC/DOCX 解析

## 目录结构

课程要求中的 `src/` 对应本仓库的源代码模块。当前项目采用 Maven 多模块工程，为保持现有构建和运行方式稳定，源码暂按模块放在仓库根目录：

```text
.
├── bootstrap/       # 后端启动模块，包含 RAG、知识库、文档摄取、后台管理、用户认证等业务代码
├── framework/       # 通用基础能力，包括响应模型、异常处理、上下文、缓存、Trace、MQ 等
├── infra-ai/        # AI 基础设施，封装 Chat、Embedding、Rerank、模型路由与健康状态
├── mcp-server/      # MCP 工具服务示例，提供销售、工单、权限、员工信息、天气等工具
├── frontend/        # React 前端，包含问答页面、知识库管理、模型管理、Trace 查看等页面
├── resources/       # 数据库脚本、Docker Compose、示例知识库文档、课程要求 PDF
├── docs/            # 项目文档、架构说明、课程报告
├── assets/          # README、报告和文档使用的截图与架构图
├── scripts/         # 辅助脚本
├── pom.xml          # Maven 父工程
└── README.md        # 项目入口说明
```

如果最终提交时老师严格要求顶层必须存在 `src/` 目录，可以在截止前做一次结构迁移：将 `bootstrap/`、`framework/`、`infra-ai/`、`mcp-server/`、`frontend/` 移入 `src/`，并同步修改根 `pom.xml` 的 `<modules>`、启动命令和文档路径。当前初版先保留可运行结构。

## 核心功能

- 知识库管理：创建知识库、维护文档、查看分块和处理状态。
- 文档摄取流水线：Fetcher、Parser、Chunker、Enhancer、Enricher、Indexer 节点化处理。
- RAG 问答：问题改写、意图识别、多通道检索、重排序、Prompt 组装和流式回答。
- 会话记忆：保存历史消息，支持摘要与上下文压缩。
- MCP 工具调用：按意图调用外部工具，并把工具结果纳入回答上下文。
- 可观测性：记录 RAG Trace，便于查看意图、检索、工具、模型调用和耗时。
- 管理后台：提供知识库、模型、数据集、链路追踪、系统配置等页面。

## 环境搭建

### 1. 依赖安装

需要提前安装：

- JDK 17
- Maven 3.8+
- Node.js 18+
- PostgreSQL 15+，建议启用 pgvector
- Redis
- Milvus，可使用 `resources/docker/` 下的 Docker Compose
- RocketMQ，可使用 `resources/docker/` 下的 Docker Compose

后端依赖安装：

```bash
mvn clean install
```

前端依赖安装：

```bash
cd frontend
npm install
```

### 2. 环境变量配置

不要在代码中硬编码 API Key。模型 Key 通过环境变量注入：

```bash
BAILIAN_API_KEY=your_key
SILICONFLOW_API_KEY=your_key
AIHUBMIX_API_KEY=your_key
```

主要后端配置位于：

```text
bootstrap/src/main/resources/application.yaml
```

数据库初始化脚本位于：

```text
resources/database/schema_pg.sql
resources/database/init_data_pg.sql
```

### 3. 启动步骤

启动后端主服务：

```bash
mvn -pl bootstrap spring-boot:run
```

启动 MCP 示例服务：

```bash
mvn -pl mcp-server spring-boot:run
```

启动前端：

```bash
cd frontend
npm run dev
```

默认后端接口：

```text
http://localhost:9090/api/ragent
```

默认 MCP 服务：

```text
http://localhost:9099
```

## 项目状态

- [x] Proposal: 已确定方向一 Agentic AI 原生开发，选题为 RAG 增强问答系统
- [x] MVP: 已具备知识库、文档摄取、RAG 问答、模型路由、Trace 和前端管理页面
- [ ] Final: 需补充最终报告中的学号姓名、Demo 截图、评估数据和最终演示说明

## 文档

- 课程报告初版：`docs/CS599_大作业报告.pdf`
- 架构说明初版：`docs/architecture.md`
- 原始架构材料：`docs/ragent-architecture.md`
- 快速启动：`docs/quick-start.md`

## 学术纪律与引用说明

本项目为课程学习和个人工程实践项目。项目使用了 Spring Boot、React、Vite、MyBatis-Plus、Apache Tika、Milvus SDK、MCP Java SDK 等开源框架或库，相关依赖以 `pom.xml` 和 `frontend/package.json` 为准。所有模型 API Key 必须通过环境变量或本地配置注入，不得提交到仓库。
