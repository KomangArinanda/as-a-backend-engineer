FROM eclipse-temurin:21-jdk
WORKDIR /app
COPY App.java .
RUN javac App.java
CMD ["java", "-Xmx48m", "-XX:+UseSerialGC", "App"]
