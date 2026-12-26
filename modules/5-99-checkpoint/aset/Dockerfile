ARG JAVA_VERSION
FROM eclipse-temurin:${JAVA_VERSION}-jre
WORKDIR /app
COPY target/toko-*.jar app.jar
USER 1000
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
