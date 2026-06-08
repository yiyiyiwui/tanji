# ===== 第一阶段：用 Maven 容器编译 jar =====
FROM maven:3.9-eclipse-temurin-21 AS builder

WORKDIR /build

# 先只拷依赖描述，利用 Docker 缓存层加速重复构建
COPY pom.xml .
COPY .mvn .mvn
COPY mvnw .
RUN chmod +x mvnw && ./mvnw -B -ntp dependency:go-offline

# 再拷源码 → 打包
COPY src ./src
RUN ./mvnw -B -ntp clean package -DskipTests

# ===== 第二阶段：运行用精简 JRE 镜像 =====
FROM eclipse-temurin:21-jre

# 中文字符集 / 时区
ENV LANG=C.UTF-8 \
    TZ=Asia/Shanghai \
    JAVA_OPTS="-Xms512m -Xmx1024m -Dfile.encoding=UTF-8"

WORKDIR /app

COPY --from=builder /build/target/tanji-server-*.jar app.jar

# 上传目录、日志目录（compose 会用 volume 挂出来）
RUN mkdir -p /var/tanji/tanji-uploads /var/log/tanji

EXPOSE 8080

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar --spring.profiles.active=${SPRING_PROFILES_ACTIVE:-prod}"]
