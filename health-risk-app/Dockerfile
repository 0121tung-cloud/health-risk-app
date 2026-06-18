# ---------- 第一階段：用 Maven 把專案編譯成一個可執行的 jar 檔 ----------
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn clean package -DskipTests

# ---------- 第二階段：只放執行需要的東西，產生的 image 體積比較小 ----------
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/health-risk-app.jar app.jar

# 大部分雲端平台 (Render / Railway) 會自動注入 PORT 環境變數；
# 本地用 docker run 測試時若沒有設定，預設用 8080。
ENV PORT=8080
EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
