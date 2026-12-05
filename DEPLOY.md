# AI-project Docker 部署练习手册

目标：在 CentOS Stream 9 虚拟机里用 **3 个容器** 把项目跑起来，熟悉 Docker 部署的完整流程。

```text
浏览器
  │  http://192.168.128.130
  ▼
┌─────────────┐      /api/*       ┌─────────────┐      JDBC       ┌─────────────┐
│   Nginx     │ ────────────────▶ │ Spring Boot │ ──────────────▶ │   MySQL     │
│  :80        │                   │   :8080     │                 │   :3306     │
│ 静态页面     │                   │ 业务接口     │                 │ 数据持久化   │
└─────────────┘                   └─────────────┘                 └─────────────┘
        └──────────────────── ai-project_backend 网络 ────────────────────┘
```

三个容器都在同一个自定义 bridge 网络里，容器之间直接用**服务名**通信：

- Nginx 访问后端：`http://app:8080`
- 后端访问数据库：`jdbc:mysql://mysql:3306/ai_project`

---

## 0. 文件说明

| 文件 | 作用 |
| --- | --- |
| `Dockerfile` | 运行镜像：只复制打好的 jar，启动快、占内存少 |
| `Dockerfile.multistage` | 可选：把 Maven 编译也放进 Docker 的多阶段构建 |
| `.dockerignore` | 构建上下文排除规则，放行 `target` 里的 jar |
| `compose.yaml` | 定义 mysql、app、nginx 三个服务及网络、卷 |
| `deploy/nginx/default.conf` | 静态页面 + `/api` 反向代理 + SSE 关闭缓冲 |
| `.env.example` | 密码、端口等配置模板，复制成 `.env` 使用 |
| `DEPLOY.md` | 本手册 |

> 为什么默认不在虚拟机里跑 Maven？
> 这台虚拟机只有 1.6 GB 内存，Maven 镜像本身约 500 MB，构建时还容易 OOM。
> 实际项目更常见的做法就是：**CI/开发机负责编译，服务器只负责运行镜像**。
> 想练多阶段构建时再用 `Dockerfile.multistage`。

> 应用镜像只装了 JRE，所以“在线代码沙箱”里 Python/C/C++/Go/Rust 等语言无法执行，
> Java 也没有 `javac`。AI 对话需要额外的 Ollama。登录、题库、知识图谱、社区等核心功能不受影响。

---

## 1. 检查虚拟机环境

```bash
docker --version
docker compose version
free -h
df -h /
hostname -I
getenforce
sudo firewall-cmd --state
```

当前这台机器的预期结果：

- CentOS Stream 9，IP `192.168.128.130`
- Docker 29.8.0，Compose v5.5.1
- 内存 1.6 GB，swap 2 GB
- 80 端口空闲；8083 被已有的 `my-web:v2` 占用，不冲突
- 3306 被宿主机 MySQL 占用；我们的 MySQL 容器**不映射** 3306，不冲突

如果 `getenforce` 返回 `Enforcing`，compose 里的 `:Z` 会处理 SELinux 标签，不用关闭 SELinux。

防火墙如果开着，放行 80：

```bash
sudo firewall-cmd --permanent --add-service=http
sudo firewall-cmd --reload
```

---

## 2. 在 Windows 上打包 jar

在 `D:\java-projects\AI-project` 执行：

```powershell
mvn -DskipTests package
```

产物：

```text
target\AI-project-0.0.1-SNAPSHOT.jar
```

确认时间是刚生成的：

```powershell
dir target\AI-project-0.0.1-SNAPSHOT.jar
```

---

## 3. 把部署包传到虚拟机

部署包已经生成在 `D:\java-projects\ai-project.tar.gz`（约 41 MB，里面包含刚打好的 jar）。
如果以后代码改了，重新执行：

```powershell
cd D:\java-projects
tar -czf ai-project.tar.gz --exclude=.git --exclude=.idea --exclude=.arts --exclude=.codeartsdoer AI-project
```

然后传到虚拟机：

```powershell
scp .\ai-project.tar.gz root@192.168.128.130:~/
```

> `scp` 会提示输入 root 密码。包里有 `target` 下的 jar，所以不要排除 `target`。
> 不想用 scp 也可以用 WinSCP 或 VMware 共享文件夹。

在 **虚拟机** 里解压：

```bash
mkdir -p ~/apps
tar -xzf ~/ai-project.tar.gz -C ~/apps
cd ~/apps/AI-project
ls -lh target/AI-project-0.0.1-SNAPSHOT.jar
```

---

## 4. 准备配置

```bash
cd ~/apps/AI-project
cp .env.example .env
openssl rand -hex 32
nano .env
```

至少修改：

```dotenv
MYSQL_ROOT_PASSWORD=你的root密码
MYSQL_PASSWORD=你的应用密码
JWT_SECRET=上一步生成的随机字符串
HTTP_PORT=80
```

检查 Compose 最终配置：

```bash
docker compose config
```

重点确认：

- `DB_URL` 是 `mysql:3306`，不是 `localhost:3306`
- `DB_USERNAME` 是 `ai_user`
- `published` 端口是 `80`
- MySQL 命令里有 `--performance-schema=OFF`

---

## 5. 构建应用镜像

```bash
docker compose build
```

因为 jar 已经打好，这一步只做：

1. 拉取 `eclipse-temurin:17-jre-alpine`（约 70 MB）
2. 创建非 root 用户
3. 复制 jar
4. 打标签 `ai-project:1.0`

如果拉镜像很慢，可以给 Docker 配国内镜像加速（**会重启 Docker，已有的 `my-app` 容器可能会停**）：

```bash
sudo mkdir -p /etc/docker
sudo tee /etc/docker/daemon.json <<'EOF'
{
  "registry-mirrors": ["https://docker.m.daocloud.io"]
}
EOF
sudo systemctl daemon-reload
sudo systemctl restart docker
```

然后再构建。

---

## 6. 启动整套服务

```bash
docker compose up -d
```

启动顺序：

```text
mysql 启动 → 健康 → app 启动 → 健康 → nginx 启动
```

查看状态：

```bash
docker compose ps
```

理想结果：

```text
ai-mysql    running (healthy)
ai-app      running (healthy)
ai-nginx    running
```

第一次启动 MySQL 时会自动执行：

```text
src/main/resources/db/schema.sql → /docker-entrypoint-initdb.d/01-schema.sql
```

不需要手动建库建表。

看应用日志：

```bash
docker compose logs -f app
```

看到 `Started AiProjectApplication` 就成功了。`Ctrl + C` 退出日志跟踪。

---

## 7. 验证部署

在虚拟机里：

```bash
curl -I http://localhost
curl "http://localhost/api/question/list?page=1&size=5"
```

浏览器访问：

```text
http://192.168.128.130
```

然后：

1. 注册一个账号
2. 登录
3. 打开题库列表
4. 刷新页面，确认前后端都正常

检查数据库：

```bash
docker compose exec mysql \
  mysql -uai_user -p"$MYSQL_PASSWORD" ai_project \
  -e "SHOW TABLES; SELECT COUNT(*) AS question_count FROM question;"
```

> 如果 shell 没有加载 `.env`，把 `$MYSQL_PASSWORD` 换成 `.env` 里的实际密码。

---

## 8. 观察容器之间的关系

```bash
docker compose ps
docker stats
```

进入应用容器：

```bash
docker compose exec app sh
getent hosts mysql
getent hosts nginx
exit
```

看 MySQL 初始化日志：

```bash
docker compose logs mysql | head -50
```

看 Nginx 访问日志：

```bash
docker compose logs -f nginx
```

---

## 9. 数据持久化练习

MySQL 数据存在命名卷 `ai-project_mysql_data` 里。

```bash
docker volume ls | grep mysql
```

先注册一个账号，然后只删除容器、不删除卷：

```bash
docker compose down
docker compose up -d
```

再次登录，账号还在，说明数据没有丢。

明确想清空数据库时才执行：

```bash
docker compose down -v
```

`-v` 会删除 `mysql_data` 卷，**数据全部丢失**，下次启动会重新执行建表脚本。

---

## 10. 修改代码后重新部署

在 Windows 上重新打包：

```powershell
mvn -DskipTests package
```

重新传 jar 或整个部署包，然后在虚拟机：

```bash
docker compose build app
docker compose up -d app
docker compose restart nginx
```

为什么最后要重启 Nginx？

> Nginx 启动时把 `app` 解析成某个容器 IP 并缓存。`docker compose up -d app` 可能重建容器、
> 分配新 IP，此时 Nginx 还拿着旧 IP，就会返回 502。重启 Nginx 让它重新解析即可。
> 生产环境通常用动态 DNS 解析或服务发现来避免这个问题。

---

## 11. 常见问题

### 端口被占用

```text
Error: Bind for 0.0.0.0:80 failed: port is already allocated
```

改 `.env`：

```dotenv
HTTP_PORT=8081
```

然后：

```bash
docker compose up -d
```

### app 反复重启

```bash
docker compose logs --tail=100 app
```

重点看：

- 数据库连不上：`DB_URL` 是否是 `mysql:3306`
- 密码错误：`.env` 里的 `MYSQL_PASSWORD` 和 `DB_PASSWORD` 是否一致（compose 已自动处理）
- 表不存在：MySQL 初始化脚本是否执行过；看 `docker compose logs mysql`
- 内存不足：`docker stats`，或者把 `JAVA_OPTS` 的 `-Xmx` 调小

### 页面 502 Bad Gateway

```bash
docker compose ps
docker compose logs --tail=100 app
docker compose restart nginx
```

### MySQL 初始化脚本没有再次执行

`/docker-entrypoint-initdb.d/` 里的脚本**只在数据目录为空时执行一次**。

想重新初始化：

```bash
docker compose down -v
docker compose up -d
```

或者手动导入：

```bash
docker compose exec -T mysql mysql -uroot -p"$MYSQL_ROOT_PASSWORD" ai_project \
  < src/main/resources/db/schema.sql
```

### SELinux 导致挂载文件读不到

如果日志里出现 `Permission denied`，确认 compose 里的挂载带了 `:Z`：

```yaml
- ./frontend:/usr/share/nginx/html:ro,Z
```

临时排查可以先执行 `getenforce`，但**不建议**直接把 SELinux 关掉。

### 构建时提示找不到 jar

先确认 Windows 上已经打包成功：

```powershell
dir target\AI-project-0.0.1-SNAPSHOT.jar
```

再确认 `.dockerignore` 里有放行规则：

```text
target/*
!target/AI-project-0.0.1-SNAPSHOT.jar
```

---

## 12. 清理练习环境

停止并删除容器、网络（保留数据库卷）：

```bash
docker compose down
```

连数据一起删除：

```bash
docker compose down -v
```

删除应用镜像：

```bash
docker image rm ai-project:1.0
```

清理构建缓存（可选）：

```bash
docker builder prune
```

---

## 13. 进阶练习（可选）

1. **多阶段构建**：内存加到 4 GB 后，试 `docker build -f Dockerfile.multistage -t ai-project:1.0 .`，对比两个 Dockerfile。
2. **加 Adminer**：浏览器里看数据库，练习“多服务 + 端口映射”。
3. **把前端做成独立 Nginx 镜像**：不再 bind mount `./frontend`，而是在 `deploy/nginx/Dockerfile` 里 `COPY frontend`。
4. **加 Ollama 容器**：`ollama/ollama` + `ollama pull deepseek-r1:7b`，练习大模型服务和数据卷。
5. **换 HTTPS**：Nginx 挂载证书，练习 443 端口和证书挂载。
6. **镜像推送到仓库**：`docker tag` + `docker push` 到阿里云/华为云镜像仓库，再在另一台机器 `docker compose pull`。
