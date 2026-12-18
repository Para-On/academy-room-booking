# T26 release image. Build it with scripts/release.sh, which packages the jar and the React build first.
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY backend/target/training-app-1.0.0.jar app.jar
COPY frontend/dist static/
ENV SPRING_WEB_RESOURCES_STATIC_LOCATIONS=file:/app/static/
USER 10001
EXPOSE 8113
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
