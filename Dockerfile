# Builds and runs IAMS in a container.
#   docker build -t iams .
#   docker run -p 8080:8080 --env-file iams.env iams
# See CONFIGURATION.md -> Docker, and deploy/docker/docker-compose.yml for IAMS with PostgreSQL.

FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
COPY src ./src
RUN mvn -B -DskipTests package

FROM eclipse-temurin:21-jre
RUN groupadd --system iams && useradd --system --gid iams --home /app iams \
    && mkdir -p /app/data /app/config && chown -R iams:iams /app
WORKDIR /app
COPY --from=build /src/target/iams-web-*.jar /app/iams.jar
USER iams
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/iams.jar"]
