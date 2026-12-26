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

RUN --mount=type=cache,target=/root/.m2 mvn -B -ntp -pl promotion-redemption-service -am dependency:go-offline

COPY campaign-analytics-contract/src campaign-analytics-contract/src
COPY promotion-redemption-service/src promotion-redemption-service/src

RUN --mount=type=cache,target=/root/.m2 mvn -B -ntp -pl promotion-redemption-service -am clean package -DskipTests

RUN cp promotion-redemption-service/target/promotion-redemption-service-0.0.1-SNAPSHOT.jar /workspace/app.jar

# RUNTIME STAGE
FROM eclipse-temurin:17-jre-jammy AS runtime

WORKDIR /app

RUN addgroup --system spring

RUN adduser --system --ingroup spring spring

COPY --from=build --chown=spring:spring /workspace/app.jar /app/app.jar

ENV SPRING_PROFILES_ACTIVE=prod
ENV SERVER_PORT=8082
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75.0 -XX:+ExitOnOutOfMemoryError"

EXPOSE 8082

USER spring:spring

ENTRYPOINT ["java", "-jar", "/app/app.jar"]

# BUILD FROM THE REPOSITORY ROOT:
# docker build -f promotion-redemption-service/Dockerfile -t flashcampaign-promotion-redemption-service:local .
#
# The root build context is required so Maven can resolve the parent POM
# and all modules in the multi-module reactor.
# The build stage uses Maven/JDK 17. The runtime stage contains only JRE 17
# and the packaged executable JAR.
# The two Maven RUN instructions are separate: dependency preparation first,
# then packaging. The BuildKit cache reuses Maven artifacts.
# The container uses the prod Spring profile and runs as non-root user spring.
