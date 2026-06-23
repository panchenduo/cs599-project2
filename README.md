# KnowPilot

KnowPilot 是一个面向企业知识库场景的 Agentic RAG 问答平台。它围绕文档解析、知识库管理、向量检索、意图识别、MCP 工具调用、模型路由和链路追踪构建完整问答闭环，帮助团队把分散文档转化为可检索、可引用、可观测的智能知识服务。

## 功能亮点

- 知识库管理：支持知识库、文档、分块、数据集和处理状态管理。
- 文档摄取流水线：覆盖 Fetcher、Parser、Chunker、Enhancer、Enricher、Indexer 等处理阶段。
- Agentic RAG：包含问题改写、意图识别、多通道检索、Rerank、Prompt 组装和 SSE 流式回答。
- 多模型接入：封装 Chat、Embedding、Rerank、模型路由、健康状态与故障切换能力。
- MCP 工具调用：提供 MCP 示例服务，可将业务工具结果纳入回答上下文。
- 会话记忆：保存历史消息，支持上下文续问和摘要压缩。
- 链路追踪：记录检索、工具调用、模型调用、耗时和回答生成过程。
- 管理控制台：提供知识库、模型、数据集、系统配置、Trace 查看等前端页面。

## 技术栈

- 后端：Java 17、Spring Boot 3、Maven 多模块、MyBatis-Plus、Sa-Token
- AI/RAG：Embedding、Vector Search、Rerank、Prompt Template、SSE、MCP
- 存储与中间件：PostgreSQL、pgvector、Milvus、Redis、RocketMQ
- 文档解析：Apache Tika，支持 Markdown、Text、PDF、DOC、DOCX 等格式
- 前端：React 18、TypeScript、Vite、Tailwind CSS、Zustand、Axios
- 部署辅助：Docker Compose、Maven Wrapper、npm

## 仓库结构

```text
.
├── bootstrap/       # 后端启动模块，包含 RAG、知识库、文档摄取、认证和后台接口
├── framework/       # 通用基础能力，包括响应模型、异常处理、缓存、Trace、MQ 等
├── infra-ai/        # AI 基础设施，封装模型调用、Embedding、Rerank 和模型路由
├── mcp-server/      # MCP 示例服务，提供销售、工单、权限、员工、天气等工具
├── frontend/        # React 管理控制台与问答页面
├── resources/       # 数据库脚本、Docker Compose、示例知识库文档和格式模板
├── docs/            # 架构说明、快速开始、检索设计和版本说明
├── assets/          # README 与文档使用的截图和架构图
├── scripts/         # 辅助脚本
└── pom.xml          # Maven 父工程
```

## 环境准备

请先安装或准备以下环境：

- JDK 17
- Maven 3.8+，也可以使用仓库内的 `mvnw`
- Node.js 18+
- PostgreSQL 15+，建议启用 pgvector
- Redis
- Milvus
- RocketMQ

Milvus 和 RocketMQ 可参考 `resources/docker/` 下的 Docker Compose 文件启动。

## 配置说明

主要后端配置位于：

```text
bootstrap/src/main/resources/application.yaml
```

数据库初始化脚本位于：

```text
resources/database/schema_pg.sql
resources/database/init_data_pg.sql
```

模型 API Key 建议通过环境变量注入，不要写入仓库：

```bash
BAILIAN_API_KEY=your_key
SILICONFLOW_API_KEY=your_key
AIHUBMIX_API_KEY=your_key
```

根据本地环境检查并调整数据库、Redis、Milvus、RocketMQ、模型服务等连接配置。

## 启动后端

安装后端依赖并编译：

```bash
./mvnw clean install
```

Windows 环境可使用：

```bash
mvnw.cmd clean install
```

启动主服务：

```bash
./mvnw -pl bootstrap spring-boot:run
```

启动 MCP 示例服务：

```bash
./mvnw -pl mcp-server spring-boot:run
```

默认后端接口地址：

```text
http://localhost:9090/api/ragent
```

默认 MCP 服务地址：

```text
http://localhost:9099
```

## 启动前端

```bash
cd frontend
npm install
npm run dev
```

构建生产包：

```bash
npm run build
```

## 文档

- 快速开始：`docs/quick-start.md`
- 架构说明：`docs/architecture.md`
- RAG 架构材料：`docs/ragent-architecture.md`
- 多通道检索设计：`docs/multi-channel-retrieval.md`
- 版本说明：`docs/releases/README.md`

## 开发建议

- 后端模块改动后优先运行 `./mvnw clean test` 或至少编译相关模块。
- 前端改动后运行 `npm run lint` 和 `npm run build`。
- 不要提交本地 `.env`、模型密钥、数据库密码或个人 IDE 临时配置。
- 新增模型、检索通道或 MCP 工具时，建议同步补充 Trace 字段和文档说明。

## License

本项目使用仓库根目录中的 `LICENSE` 文件约定授权方式。
