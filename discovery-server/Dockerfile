# syntax=docker/dockerfile:1.7

# BUILD STAGE
FROM maven:3.9.9-eclipse-temurin-17 AS build

WORKDIR /workspace

COPY pom.xml ./
COPY campaign-analytics-contract/pom.xml campaign-analytics-contract/pom.xml
COPY discovery-server/pom.xml discovery-server/pom.xml
COPY admin-server/pom.xml admin-server/pom.xml
COPY api-gateway/pom.xml api-gateway/pom.xml
COPY promotion-catalog-service/pom.xml promotion-catalog-service/pom.xml
COPY promotion-redemption-service/pom.xml promotion-redemption-service/pom.xml
COPY campaign-analytics-lambda/pom.xml campaign-analytics-lambda/pom.xml
COPY admin-server/pom.xml admin-server/pom.xml
COPY api-gateway/pom.xml api-gateway/pom.xml
COPY promotion-catalog-service/pom.xml promotion-catalog-service/pom.xml
COPY promotion-redemption-service/pom.xml promotion-redemption-service/pom.xml

RUN --mount=type=cache,target=/root/.m2 mvn -B -ntp -pl discovery-server -am dependency:go-offline

COPY discovery-server/src discovery-server/src

RUN --mount=type=cache,target=/root/.m2 mvn -B -ntp -pl discovery-server -am clean package -DskipTests

RUN cp discovery-server/target/discovery-server-0.0.1-SNAPSHOT.jar /workspace/app.jar

# RUNTIME STAGE
FROM eclipse-temurin:17-jre-jammy AS runtime

WORKDIR /app

RUN addgroup --system spring

RUN adduser --system --ingroup spring spring

COPY --from=build --chown=spring:spring /workspace/app.jar /app/app.jar

ENV SPRING_PROFILES_ACTIVE=prod
ENV SERVER_PORT=8761
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75.0 -XX:+ExitOnOutOfMemoryError"

EXPOSE 8761

USER spring:spring

ENTRYPOINT ["java", "-jar", "/app/app.jar"]

# BUILD FROM THE REPOSITORY ROOT:
# docker build -f discovery-server/Dockerfile -t flashcampaign-discovery-server:local .
#
# The root build context is required so Maven can resolve the parent POM
# and all modules in the multi-module reactor.
# The build stage uses Maven/JDK 17. The runtime stage contains only JRE 17
# and the packaged executable JAR.
# The two Maven RUN instructions are separate: dependency preparation first,
# then packaging. The BuildKit cache reuses Maven artifacts.
# The container uses the prod Spring profile and runs as non-root user spring.
