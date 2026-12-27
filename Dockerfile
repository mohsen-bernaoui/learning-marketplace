# One build for every Java service; MODULE picks which jar goes into the image.
FROM eclipse-temurin:17-jdk AS build
WORKDIR /src
COPY . .
# The Gradle home is a build cache, so an interrupted download resumes instead of starting over.
RUN --mount=type=cache,target=/root/.gradle ./gradlew bootJar --no-daemon -q

FROM eclipse-temurin:17-jre-alpine
ARG MODULE
RUN adduser -D -u 10001 app
USER app
WORKDIR /app
COPY --from=build /src/${MODULE}/build/libs/app.jar app.jar
HEALTHCHECK --interval=5s --timeout=3s --start-period=60s --retries=20 \
  CMD wget -qO- http://127.0.0.1:8080/actuator/health || exit 1
ENTRYPOINT ["java", "-XX:+UseSerialGC", "-Xms64m", "-Xmx256m", "-jar", "app.jar"]
