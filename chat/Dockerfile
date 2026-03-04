FROM eclipse-temurin:17-jre-jammy

WORKDIR /app

# Create non-root user
RUN useradd -m appuser
USER appuser

COPY target/chat-0.0.1-SNAPSHOT.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]