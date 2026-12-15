# Stage 1: split the fat jar into layers
FROM eclipse-temurin:21-jre-noble AS builder
WORKDIR /builder
COPY target/acme-support-*.jar application.jar
RUN java -Djarmode=tools -jar application.jar \
    extract --layers --destination extracted

# Stage 2: the image we ship; JRE only, no build tools
FROM eclipse-temurin:21-jre-noble
RUN useradd --system --uid 10001 agent
WORKDIR /application
# Least-changing layers first, our own classes last
COPY --from=builder /builder/extracted/dependencies/ ./
COPY --from=builder /builder/extracted/spring-boot-loader/ ./
COPY --from=builder /builder/extracted/snapshot-dependencies/ ./
COPY --from=builder /builder/extracted/application/ ./
USER 10001
EXPOSE 8080
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"
HEALTHCHECK --interval=10s --timeout=3s --start-period=30s \
    CMD curl -fs localhost:8080/actuator/health/liveness \
    || exit 1
# Exec form: java is PID 1 and gets the stop signal
ENTRYPOINT ["java", "-jar", "application.jar"]
