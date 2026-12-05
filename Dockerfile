# 运行镜像：jar 已经在 Windows/CI 上打好，这里只负责运行
FROM eclipse-temurin:17-jre-alpine

ENV TZ=Asia/Shanghai \
    JAVA_OPTS="-Xms128m -Xmx384m"

# tzdata 让容器内时区正确；创建非 root 用户运行应用
RUN apk add --no-cache tzdata \
    && addgroup -S app \
    && adduser -S app -G app

WORKDIR /app

# 只复制构建产物，不带源码、Maven 和本地缓存
COPY target/AI-project-0.0.1-SNAPSHOT.jar app.jar

RUN mkdir -p /tmp/sandbox \
    && chown -R app:app /app /tmp/sandbox

USER app

EXPOSE 8080

# exec 让 java 成为 1 号进程，docker stop 时能正确收到信号
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
