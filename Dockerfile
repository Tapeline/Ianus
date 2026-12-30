# Runtime-only image: the boot jar is built on the host with JDK 17
# (see compose.yaml / README):  ./gradlew :ianus-start:bootJar
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY ianus-start/build/libs/ianus-start.jar app.jar
COPY keys ./keys
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]