FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY core-api/pom.xml core-api/pom.xml
COPY notification-worker/pom.xml notification-worker/pom.xml
COPY shared-contracts/pom.xml shared-contracts/pom.xml
COPY core-api/src core-api/src
COPY shared-contracts/src shared-contracts/src
RUN mvn -pl core-api -am clean package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /opt/app
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/*
COPY --from=build /app/core-api/target/core-api-*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
