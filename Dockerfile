# ---------- 构建阶段：Maven + JDK 17 打包 ----------
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY pom.xml .
COPY backend ./backend
COPY frontend ./frontend
COPY database ./database
RUN mvn -q -DskipTests package

# ---------- 运行阶段：精简 JRE 17 ----------
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /build/target/swap.jar /app/app.jar
EXPOSE 18088

# 通过环境变量连接外置 MySQL，容器内不启动独立数据库实例
ENV DB_HOST=mysql \
    DB_PORT=3306 \
    DB_NAME=swap_course \
    DB_USER=swap

ENTRYPOINT ["java", "-Dfile.encoding=UTF-8", "-jar", "/app/app.jar"]
