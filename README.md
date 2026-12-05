# AI 学习助手

一个面向编程学习的全栈练习平台：AI 对话、在线代码沙箱、题库判题、知识图谱、学习路径与交流社区。

后端为 Spring Boot 单体应用，同时托管前端静态页面，启动后直接访问 `http://localhost:8080` 即可。

## 技术栈

| 层 | 技术 |
| --- | --- |
| 后端 | Spring Boot 3.5.13、Java 17 |
| AI | Spring AI 1.0.0 + Ollama（默认 `deepseek-r1:7b`） |
| 数据库 | MySQL + MyBatis-Plus 3.5.15 |
| 鉴权 | JWT（jjwt 0.12.6）+ 自定义 Filter / Interceptor |
| 密码 | BCrypt（兼容历史 SHA-256 并在登录时自动升级） |
| 前端 | 原生 HTML / CSS / JavaScript，CodeMirror、D3、ECharts 均已本地化 |

## 功能

- **AI 对话**：SSE 流式输出，上下文持久化到 `chat_message`，重启后仍可续聊
- **代码沙箱**：Python / Java / JavaScript / TypeScript / C / C++ / Go / Rust 在线运行
- **题库判题**：提交代码、执行测试用例、记录提交历史
- **收藏与错题本**：收藏题目、自动收集错题
- **知识图谱**：D3 力导向图，展示掌握度、前置依赖与薄弱点，布局保存在浏览器本地
- **学习路径**：基于前置依赖做拓扑排序，AI 生成个性化建议
- **交流社区**：发帖、回复、点赞

## 快速开始

### 1. 环境要求

- JDK 17+
- Maven 3.6+
- MySQL 8.x
- （可选）Ollama，用于 AI 功能

### 2. 初始化数据库

```bash
mysql -uroot -p -e "CREATE DATABASE IF NOT EXISTS ai_project DEFAULT CHARSET utf8mb4;"
mysql -uroot -p ai_project < src/main/resources/db/schema.sql
```

> `schema.sql` 包含建表语句与初始题库 / 知识图谱数据，只需手动执行一次。
> 应用启动时 `DataInitializer` 会做增量补齐，不会重复插入已有数据。

### 3. 配置

默认配置即可在本机运行。如需修改，使用环境变量（无需改动代码）：

| 环境变量 | 默认值 | 说明 |
| --- | --- | --- |
| `SERVER_PORT` | `8080` | 服务端口 |
| `DB_URL` | `jdbc:mysql://localhost:3306/ai_project?...` | 数据库连接 |
| `DB_USERNAME` | `root` | 数据库用户名 |
| `DB_PASSWORD` | `123450` | 数据库密码 |
| `JWT_SECRET` | 内置开发密钥 | 生产环境务必替换 |
| `JWT_EXPIRATION` | `86400000` | Token 有效期（毫秒） |
| `OLLAMA_BASE_URL` | `http://localhost:11434` | Ollama 地址 |
| `OLLAMA_MODEL` | `deepseek-r1:7b` | 对话模型 |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:8080,http://127.0.0.1:8080` | 允许的跨域来源 |

### 4. 启动

```bash
mvn spring-boot:run
```

看到 `Tomcat started on port 8080` 后访问：<http://localhost:8080>

### 5. 启用 AI 功能（可选）

```bash
ollama pull deepseek-r1:7b
ollama serve
```

Ollama 未启动时，AI 对话与代码分析会返回友好提示，其余功能不受影响。

## 目录结构

```text
AI-project/
├── frontend/                     # 前端静态资源（构建时复制到 static/）
│   ├── index.html
│   ├── app.js
│   ├── *.css
│   ├── codemirror/               # 本地编辑器资源
│   └── vendor/                   # 本地 ECharts / D3
├── src/main/java/com/dabian/
│   ├── common/                   # JWT、权限注解、统一响应、全局异常
│   ├── config/                   # CORS、MyBatis-Plus、ChatClient、数据初始化
│   └── modules/                  # user / chat / sandbox / question / submission
│                                 # favorite / progress / knowledge / learningpath / community
└── src/main/resources/
    ├── application.yml
    └── db/schema.sql             # 建表 + 初始数据
```

## 安全说明

- 用户查询、修改、删除接口仅管理员可用；教师可查询用户信息
- 参考答案仅教师/管理员或已通过该题的用户可查看
- 密码使用 BCrypt 存储，历史 SHA-256 数据在登录成功后自动迁移
- 生产环境请替换 `JWT_SECRET`、数据库密码，并把 CORS 来源限制为真实域名
- 代码沙箱直接运行在宿主机上，仅适合本地/内网使用；公网部署前应改用容器隔离

## 常用命令

```bash
# 编译
mvn -DskipTests compile

# 打包
mvn -DskipTests package

# 运行 jar
java -jar target/AI-project-0.0.1-SNAPSHOT.jar
```
