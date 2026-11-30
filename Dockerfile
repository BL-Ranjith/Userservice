FROM eclipse-temurin:17-jre-alpine AS runtime

WORKDIR /app

# Copy the built jar (adjust version if needed)
COPY target/user-service-*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java","-jar","/app/app.jar"]
