FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /project
COPY pom.xml .
COPY src ./src
RUN mvn -B package

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /project/target/expense-tracker-*.jar pocket.jar
ENV SERVER_ADDRESS=0.0.0.0
USER 10001
ENTRYPOINT ["sh", "-c", "exec java -jar pocket.jar --server.port=${PORT:-8080}"]
