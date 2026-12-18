# --- Stage 1: Build JAR ---
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace

# Cache dependencies first so source edits don't re-download Maven artifacts
COPY pom.xml .
COPY .mvn .mvn
COPY mvnw .
RUN chmod +x mvnw && ./mvnw -B -DskipTests dependency:go-offline

# Copy source and build executable Spring Boot JAR
COPY src src
RUN ./mvnw -B -DskipTests package

# --- Stage 2: Runtime JRE ---
FROM eclipse-temurin:21-jre-alpine AS runtime
WORKDIR /app

# Create non-root user/group (UID/GID 10001)
RUN addgroup -g 10001 -S ledgerflow && adduser -u 10001 -S ledgerflow -G ledgerflow

# Copy only the packaged Spring Boot JAR (excludes *.jar.original)
COPY --from=build --chown=ledgerflow:ledgerflow /workspace/target/ledgerflow-*.jar /app/app.jar

USER 10001:10001
EXPOSE 8080

# --enable-preview is required to match maven-compiler-plugin's <compilerArgs>
ENV JAVA_OPTS="--enable-preview -XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0"
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]