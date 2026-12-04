# syntax=docker/dockerfile:1

FROM --platform=$BUILDPLATFORM node:22-alpine AS frontend
WORKDIR /build/frontend
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY frontend/ ./
RUN npm run build

FROM --platform=$BUILDPLATFORM maven:3.9-eclipse-temurin-21 AS backend
WORKDIR /build
COPY backend/pom.xml backend/pom.xml
RUN mvn -B -f backend/pom.xml dependency:go-offline
COPY backend/ backend/
COPY --from=frontend /build/frontend/dist backend/src/main/resources/static
RUN mvn -B -f backend/pom.xml package -DskipTests

FROM eclipse-temurin:21-jre-alpine
RUN apk add --no-cache docker-cli docker-cli-compose tzdata wget \
    && addgroup -S dockerpilot \
    && adduser -S -G dockerpilot dockerpilot
WORKDIR /app
COPY --from=backend /build/backend/target/docker-pilot-backend-0.1.0.jar /app/app.jar
COPY deploy/config/application-prod.yml /app/config/application-prod.yml
RUN mkdir -p /app/data /app/logs && chown -R dockerpilot:dockerpilot /app
USER dockerpilot
ENV TZ=Asia/Shanghai \
    DOCKERPILOT_DATA_DIR=/app/data \
    DOCKER_HOST=unix:///var/run/docker.sock \
    SPRING_PROFILES_ACTIVE=prod
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=5s --start-period=40s --retries=3 \
  CMD wget -qO- http://127.0.0.1:8080/actuator/health || exit 1
ENTRYPOINT ["java","-jar","/app/app.jar","--spring.config.additional-location=file:/app/config/"]
