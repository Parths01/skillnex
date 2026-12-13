# ─────────────────────────────────────────────
# Stage 1: Build with Maven
# ─────────────────────────────────────────────
FROM maven:3.10.2-eclipse-temurin-25-alpine AS build
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -q
COPY src ./src
RUN mvn clean package -DskipTests -q

# ─────────────────────────────────────────────
# Stage 2: Run with minimal JRE
# ─────────────────────────────────────────────
FROM eclipse-temurin:25-jre-alpine
WORKDIR /app

RUN addgroup -S skillnex && adduser -S skillnex -G skillnex
USER skillnex

COPY --from=build /app/target/learnova-backend-1.0.0.jar app.jar

EXPOSE 8080

ENV PORT=8080
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75.0 -XX:+UseG1GC -XX:+ExitOnOutOfMemoryError"

HEALTHCHECK --interval=30s --timeout=10s --start-period=40s --retries=3 \
  CMD wget -qO- "http://localhost:${PORT}/actuator/health" | grep -q '"status":"UP"'

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
