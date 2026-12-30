# ── Build stage: compile and package the jar ──
FROM eclipse-temurin:17-jdk AS build
WORKDIR /app

COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline

COPY src src
RUN ./mvnw -B -q -DskipTests package

# ── Run stage: small JRE image ──
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/rubiks-solver-1.0.0.jar app.jar

# Fits Render's free 512 MB instance; Render sets $PORT.
ENV JAVA_OPTS="-XX:MaxRAMPercentage=70 -XX:+UseSerialGC -Xss512k"
EXPOSE 8080
CMD ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
