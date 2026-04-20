FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY notification-worker/pom.xml notification-worker/pom.xml
COPY core-api/pom.xml core-api/pom.xml
COPY shared-contracts/pom.xml shared-contracts/pom.xml
COPY notification-worker/src notification-worker/src
COPY shared-contracts/src shared-contracts/src
RUN mvn -pl notification-worker -am clean package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /opt/app
COPY --from=build /app/notification-worker/target/notification-worker-*.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
