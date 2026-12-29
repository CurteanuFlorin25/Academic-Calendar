# ---------- Etapa 1: compilare ----------
FROM maven:3-eclipse-temurin-21 AS build
WORKDIR /build

# Mai întâi pom.xml: dependențele se descarcă o singură dată și se rețin în cache
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src ./src
RUN mvn -B -q clean package -DskipTests

# ---------- Etapa 2: rulare ----------
FROM eclipse-temurin:21-jre
WORKDIR /app

# curl e necesar pentru healthcheck
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/*

# utilizator fără drepturi de administrator + foldere de scriere
RUN useradd --system --create-home appuser \
    && mkdir -p /app/exports /app/logs \
    && chown -R appuser:appuser /app

COPY --from=build /build/target/*.jar app.jar
RUN chown appuser:appuser app.jar

USER appuser
EXPOSE 8081

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
