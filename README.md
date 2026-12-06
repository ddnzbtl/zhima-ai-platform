# 智码 · AI 编程学习平台

一个面向编程学习的全栈智能实训平台：AI 对话、随行智码 Agent、在线代码沙箱、力扣风格题库判题、知识图谱、学习路径与交流社区。

后端为 Spring Boot 单体应用，同时托管前端静态页面，启动后直接访问 `http://localhost:8083` 即可。

## 技术栈

| 层 | 技术 |
| --- | --- |
| 后端 | Spring Boot 3.5.13、Java 17 |
| AI | Spring AI OpenAI-compatible + DeepSeek API（默认 `deepseek-flash`） |
| 数据库 | MySQL 8.x + MyBatis-Plus 3.5.15 |
| 鉴权 | JWT（jjwt 0.12.6）+ 自定义 Filter / Interceptor |
| 密码 | BCrypt（兼容历史 SHA-256 并在登录时自动升级） |
| 前端 | 原生 HTML / CSS / JavaScript，CodeMirror、D3、ECharts 均已本地化（支持亮色/黑夜模式） |

## 核心功能

- **AI 对话**：SSE 流式输出、结构化 Markdown / 代码块复制、思考耗时状态栏，上下文持久化到 `chat_message`
- **随行智码 Agent**：可拖拽悬浮助手，感知当前所在页签与编辑器代码上下文
- **代码沙箱**：Python / Java / JavaScript / TypeScript / C / C++ / Go / Rust 在线运行，支持拖拽调整分栏与终端高度，内置 AI「解释」与「诊断与优化」
- **题库判题**：内置 24+ 道经典算法题，分屏做题 IDE，支持 `class Solution`（含 `ListNode` / `TreeNode`）自动反射驱动判题，支持 `local` 与 `docker` 双模式隔离
- **错题本与收藏**：自动收集未通过题目、支持重练与快速筛选
- **知识图谱 & 学习路径**：D3 力导向图展示掌握度与前置依赖，结合 AI 生成个性化学习建议
- **交流社区**：发帖、嵌套回复（支持 `@` 回复他人）、点赞与标签筛选

## 界面预览

| AI 对话（结构化流式回答） | 代码沙箱 & 随行智码 Agent |
| :---: | :---: |
| ![AI 对话](docs/screenshots/chat-v2.png) | ![代码沙箱与智码 Agent](docs/screenshots/sandbox-agent.png) |

| 分屏做题与自动判题 | 错题与收藏复习中心 |
| :---: | :---: |
| ![分屏做题与判题](docs/screenshots/judge.png) | ![错题与收藏复习中心](docs/screenshots/wrong-book.png) |

| AI 多轮上下文记忆 | |
| :---: | :---: |
| ![AI 多轮上下文记忆](docs/screenshots/chat-memory.png) | |

## 快速开始

### 1. 环境要求

- JDK 17+
- Maven 3.6+
- MySQL 8.x
- DeepSeek API Key（用于 AI 对话与代码分析）
- （可选）Docker（启用 `JUDGE_MODE=docker` 容器沙箱判题时需要）

### 2. 初始化数据库

```bash
mysql -uroot -p -e "CREATE DATABASE IF NOT EXISTS ai_project DEFAULT CHARSET utf8mb4;"
mysql -uroot -p ai_project < src/main/resources/db/schema.sql
```

> `schema.sql` 仅需在首次建库时执行一次；内置题库与知识图谱会在应用启动时由 `DataInitializer` 自动增量补齐。

### 3. 配置环境变量（`.env`）

复制项目根目录的 `.env.example` 为 `.env`（`.env` 已被 `.gitignore` 忽略，不会提交到 Git），填入你的配置：

```bash
cp .env.example .env
```

主要环境变量说明：

| 环境变量 | 默认值 / 示例 | 说明 |
| --- | --- | --- |
| `SERVER_PORT` | `8083` | 服务端口 |
| `DB_URL` | `jdbc:mysql://localhost:3306/ai_project?...` | MySQL 连接地址 |
| `DB_USERNAME` | 必填（如 `root`） | 数据库用户名 |
| `DB_PASSWORD` | 必填 | 数据库密码 |
| `JWT_SECRET` | 必填（建议 32 位以上随机串） | JWT 签名密钥 |
| `AI_BASE_URL` | `https://api.deepseek.com` | OpenAI 兼容 API 地址 |
| `AI_API_KEY` | 必填（`sk-...`） | DeepSeek API Key |
| `AI_MODEL` | `deepseek-flash` | 对话模型 |
| `AI_MAX_TOKENS` | `1024` | 单次回复最大 Token 上限 |
| `JUDGE_MODE` | `local` | 判题模式：`local`（本机）或 `docker`（容器隔离） |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:8080,http://127.0.0.1:8080` | 允许的跨域来源 |

### 4. 启动

```bash
mvn spring-boot:run
```

看到 `Tomcat started on port 8083` 后访问：<http://localhost:8083>

## 目录结构

```text
AI-project/
├── frontend/                     # 前端静态资源（构建时复制到 static/）
│   ├── index.html
│   ├── app.js
│   ├── *.css
│   ├── codemirror/               # 本地编辑器资源
│   └── vendor/                   # 本地 ECharts / D3
├── src/main/java/com/zhima/
│   ├── common/                   # JWT、权限注解、统一响应、全局异常
│   ├── config/                   # CORS、MyBatis-Plus、ChatClient、数据初始化
│   └── modules/                  # user / chat / sandbox / question / submission
│                                 # favorite / progress / knowledge / learningpath / community
└── src/main/resources/
    ├── application.yml
    └── db/schema.sql             # 数据库建表脚本
```

## 安全说明

- 所有敏感配置（`AI_API_KEY`、`DB_USERNAME`、`DB_PASSWORD`、`JWT_SECRET`）均通过 `.env` 或环境变量注入，仓库中不保留明文密钥
- 用户查询、修改、删除接口仅管理员可用；参考答案仅教师/管理员或已通过该题的用户可查看
- 密码使用 BCrypt 存储，历史 SHA-256 数据在登录成功后自动迁移
- 公网部署建议设置 `JUDGE_MODE=docker`（默认开启 `--network=none`、`--read-only`、内存/CPU/PID 上限）并限制 `CORS_ALLOWED_ORIGINS`

## 常用命令

```bash
# 编译
mvn -DskipTests compile

# 打包
mvn -DskipTests package

# 运行 jar
java -jar target/AI-project-0.0.1-SNAPSHOT.jar
```
