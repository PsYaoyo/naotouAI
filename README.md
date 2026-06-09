# 挠头用AI (Naotou AI)

企业内部智能问答平台 — 基于内部知识库文档和大语言模型，帮助员工解决难题。

## 技术栈

| 层 | 技术 |
|---|---|
| 前端 | Vue 3 + Vite + Element Plus + Pinia + Vue Router + Axios |
| 后端框架 | Spring Boot 3.2.x + Spring Cloud 2023.0.x + Spring AI 1.0.x |
| 微服务治理 | Nacos |
| ORM | MyBatis-Plus 3.5.x |
| 数据库 | MySQL（业务数据）+ PostgreSQL + pgvector（向量存储） |
| 缓存 | Redis |
| 文档解析 | Apache Tika 2.9.x + JGit |
| LLM | Spring AI 抽象层（默认 OpenAI 兼容 API） |

## 项目结构

```
naotouAI/
├── backend/                          # Maven 多模块项目
│   ├── pom.xml                       # 父 POM
│   ├── naotou-common/                # 公共模块（DTO、枚举、异常、工具类）
│   ├── naotou-gateway/               # API 网关（端口 8080）
│   ├── naotou-auth/                  # 认证服务（端口 8081）
│   ├── naotou-chat/                  # 聊天服务（端口 8082）
│   └── naotou-knowledge/             # 知识库服务（端口 8083）
├── frontend/                         # Vue 3 前端项目
├── docs/
│   └── sql/                          # 数据库初始化脚本
└── README.md
```

## 微服务模块

| 模块 | 端口 | 职责 |
|---|---|---|
| naotou-gateway | 8080 | API 网关、JWT 鉴权、CORS、路由转发 |
| naotou-auth | 8081 | 企业微信 OAuth2 登录、Token 签发/刷新/注销 |
| naotou-chat | 8082 | LLM 流式对话（SSE）、会话管理、RAG 编排 |
| naotou-knowledge | 8083 | 知识库管理、文档解析/向量化、语义搜索、定时同步 |

## 快速开始

### 环境要求

- JDK 17+
- Maven 3.8+
- Node.js 18+
- MySQL 8.0+
- PostgreSQL 15+（需安装 pgvector 扩展）
- Redis 6+
- Nacos 2.x

### 1. 初始化数据库

```bash
# MySQL
mysql -u root -p < docs/sql/V1__mysql_init.sql

# PostgreSQL
psql -U postgres -c "CREATE DATABASE naotou_vector;"
psql -U postgres -d naotou_vector < docs/sql/V2__pg_init.sql
```

### 2. 启动后端服务

```bash
cd backend
mvn clean install -DskipTests

# 按顺序启动
mvn -pl naotou-auth spring-boot:run
mvn -pl naotou-gateway spring-boot:run
mvn -pl naotou-chat spring-boot:run
mvn -pl naotou-knowledge spring-boot:run
```

### 3. 启动前端

```bash
cd frontend
npm install
npm run dev
```

访问 http://localhost:3000

### 4. 配置环境变量

| 变量 | 说明 | 默认值 |
|---|---|---|
| NACOS_ADDR | Nacos 地址 | localhost:8848 |
| MYSQL_HOST | MySQL 地址 | localhost |
| PG_HOST | PostgreSQL 地址 | localhost |
| REDIS_HOST | Redis 地址 | localhost |
| OPENAI_API_KEY | OpenAI API Key | - |
| OPENAI_BASE_URL | OpenAI API 地址 | https://api.openai.com |
| WECHAT_CORP_ID | 企业微信 CorpID | - |
| WECHAT_SECRET | 企业微信 Secret | - |
| JWT_SECRET | JWT 签名密钥 | (内置默认值) |

## 功能特性

- **企业微信扫码登录** — OAuth2 授权，Token 自动刷新
- **流式 AI 对话** — SSE 实时流式响应，支持 Markdown 渲染
- **RAG 检索增强** — 基于知识库文档的语义搜索增强回答
- **知识库管理** — 支持代码仓库（Git）和文档（文件/语雀/腾讯文档）
- **定时同步** — 知识库自动定时同步，支持手动触发
- **代码语法高亮** — 回答中的代码块自动高亮显示