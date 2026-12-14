# ---------- 1) build the jar ----------
FROM eclipse-temurin:17-jdk-jammy AS build
WORKDIR /build

# dependencies first (cached unless pom.xml changes)
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw && ./mvnw -B -q dependency:go-offline

COPY src src
# application.properties itself is NOT in the image (it holds secrets, see .dockerignore);
# the .example file provides the defaults, real values come from environment variables (docker-compose.yml)
RUN cp src/main/resources/application.properties.example src/main/resources/application.properties \
 && ./mvnw -B -q -DskipTests package \
 && cp target/*.jar /build/app.jar

# ---------- 2) small runtime image ----------
FROM eclipse-temurin:17-jre-jammy
# libgomp1: needed by ONNX Runtime / FFmpeg natives, curl: healthcheck
RUN apt-get update \
 && apt-get install -y --no-install-recommends libgomp1 curl \
 && rm -rf /var/lib/apt/lists/* \
 && useradd --create-home --shell /usr/sbin/nologin app \
 && mkdir -p /data /models \
 && chown -R app:app /data /models

USER app
WORKDIR /app
COPY --from=build /build/app.jar app.jar

ENV JAVA_OPTS="-XX:MaxRAMPercentage=70 -Dorg.bytedeco.javacpp.cachedir=/home/app/.javacpp"
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
