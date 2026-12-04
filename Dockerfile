FROM maven:3.9.11-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml .
COPY src src
RUN mvn -q -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --uid 10001 familygrowth
RUN install -d -m 0700 -o 10001 /app/private-health
ENV MEDICAL_STORAGE_ROOT=/app/private-health
COPY --from=build /workspace/target/children-assistantor-*.jar app.jar
USER familygrowth
EXPOSE 8080
ENTRYPOINT ["java","-jar","/app/app.jar","--spring.profiles.active=prod"]
