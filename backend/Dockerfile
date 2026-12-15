FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /workspace

# 先复制 pom，利用 Docker 层缓存下载依赖
COPY pom.xml .
RUN mvn -q -B -DskipTests dependency:go-offline

COPY src ./src
RUN mvn -q -B -DskipTests package

FROM eclipse-temurin:17-jre-jammy
WORKDIR /app

# 面试报告 PDF 需要中文字体；容器内不依赖宿主机字体
RUN apt-get update \
    && apt-get install -y --no-install-recommends fonts-wqy-microhei \
    && rm -rf /var/lib/apt/lists/*

RUN groupadd -r app && useradd -r -g app app
COPY --from=build /workspace/target/yunshu-zhixue-api-*.jar app.jar
RUN chown -R app:app /app
USER app

EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]