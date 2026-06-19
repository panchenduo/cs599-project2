# CS599 Project

这是我的 CS599 课程项目，也是我用来练习 Java 后端、RAG 检索增强生成和前后端分离开发的个人项目。

项目主要目标不是做一个“官方平台”，而是把一个可以运行的 AI 知识库问答系统搭起来：用户可以上传或维护知识文档，系统把文档解析、分块、向量化之后用于检索，再结合大模型生成回答。项目里也包含了一些管理后台页面，用来查看知识库、文档、模型配置、链路追踪等信息。

## 我做了什么

目前项目大致包含这些模块：

- 文档知识库：支持知识库、文档、分块等基础管理。
- RAG 问答：根据用户问题检索相关文档片段，再交给大模型生成回答。
- 多模型配置：支持不同模型服务的配置和路由。
- 会话与反馈：保存聊天会话，并支持对回答进行反馈。
- 管理后台：用 React 做了一个简单后台界面，方便查看和维护数据。
- MCP 示例服务：提供一些工具调用示例，用来测试 Agent / MCP 相关流程。

## 技术栈

后端：

- Java 17
- Spring Boot 3
- Maven 多模块
- MyBatis-Plus
- Redis
- PostgreSQL / pgvector
- Milvus
- RocketMQ
- Sa-Token

前端：

- React
- TypeScript
- Vite
- Tailwind CSS
- Zustand
- Axios

AI 相关：

- Embedding 向量化
- 向量检索
- Rerank
- Prompt 模板
- 流式回答
- 多模型供应商配置

## 项目结构

```text
.
├── bootstrap      # 后端启动模块和主要业务代码
├── framework      # 通用基础能力
├── infra-ai       # 模型调用、向量化、rerank 等 AI 基础设施
├── mcp-server     # MCP 工具服务示例
├── frontend       # React 前端
├── resources      # 数据库脚本、Docker 配置和示例文档
├── docs           # 一些开发过程中的设计记录
└── assets         # README 和文档里用到的图片
```

## 本地运行

### 1. 准备环境

需要提前安装：

- JDK 17
- Maven
- Node.js
- MySQL 或 PostgreSQL
- Redis
- Milvus

如果只是看代码，可以先不用把所有中间件都跑起来；如果要完整体验知识库问答流程，需要准备数据库、Redis 和向量数据库。

### 2. 配置环境变量

模型 API Key 不直接写在配置文件里，建议通过环境变量传入：

```bash
BAILIAN_API_KEY=your_key
SILICONFLOW_API_KEY=your_key
```

后端配置主要在：

```text
bootstrap/src/main/resources/application.yaml
```

根据自己的数据库、Redis、Milvus 地址修改即可。

### 3. 启动后端

```bash
mvn clean install
mvn -pl bootstrap spring-boot:run
```

### 4. 启动前端

```bash
cd frontend
npm install
npm run dev
```

前端默认由 Vite 启动，具体访问地址以终端输出为准。

## 数据库脚本

数据库相关脚本放在：

```text
resources/database
```

可以根据自己使用的数据库选择对应脚本初始化表结构和基础数据。

## 目前状态

这个项目还在整理和改造中。现在代码量比较大，有些模块是为了实验不同 RAG 方案保留下来的，所以不是每个地方都已经完全精简。

我后面计划继续做几件事：

- 清理旧代码和重复配置。
- 补充更清楚的启动步骤。
- 把本地开发环境做成更简单的一键启动方式。
- 继续完善知识库上传、检索和回答链路。
- 给关键后端逻辑补一些测试。

## 备注

这是一个个人学习和课程项目，主要用来展示我对 RAG 系统、Java 后端工程和前后端分离项目的理解。项目会持续调整，不追求一开始就做成很完整的产品形态。
