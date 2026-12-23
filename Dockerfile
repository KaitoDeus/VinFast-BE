# Stage 1: Build JAR with Maven & JDK 25
FROM maven:3.9.11-eclipse-temurin-25 AS build
WORKDIR /app

COPY pom.xml .
COPY src ./src
RUN --mount=type=cache,target=/root/.m2 mvn -B package -DskipTests

# Stage 2: Lightweight JRE 25 Runtime
FROM eclipse-temurin:25-jre-alpine
WORKDIR /app

RUN apk add --no-cache ttf-dejavu \
    && addgroup -S spring && adduser -S spring -G spring \
    && mkdir -p /app/uploads/attachments \
    && chown -R spring:spring /app

COPY --from=build /app/target/*.jar app.jar

USER spring:spring
EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=45s --retries=3 \
  CMD wget --no-verbose --tries=1 --spider http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["java", "-jar", "app.jar"]
