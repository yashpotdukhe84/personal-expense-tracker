FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /project
COPY pom.xml .
COPY src ./src
COPY cloud/entry.html cloud/schema.sql ./src/main/resources/
COPY cloud/ExpenseController.java cloud/CloudSecurity.java ./src/main/java/com/yash/tracker/
COPY cloud/CloudSecurityTest.java ./src/test/java/com/yash/tracker/
RUN sed -i 's/<body>/<body data-hosted="true">/' src/main/resources/static/index.html
RUN mvn -B -Phosted package

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /project/target/expense-tracker-*.jar pocket.jar
ENV SERVER_ADDRESS=0.0.0.0 SERVER_FORWARD_HEADERS_STRATEGY=framework
ENV SERVER_SERVLET_SESSION_COOKIE_SECURE=true SERVER_SERVLET_SESSION_COOKIE_HTTP_ONLY=true
USER 10001
ENTRYPOINT ["sh", "-c", "exec java -jar pocket.jar --server.port=${PORT:-8080}"]
