FROM gradle:8.14.4-jdk21 AS build

WORKDIR /workspace
COPY . .
RUN GRADLE_OPTS='-Dorg.gradle.native=false' gradle --no-daemon :app:bootJar

FROM eclipse-temurin:21-jre

WORKDIR /app
COPY --from=build /workspace/app/build/libs/*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
