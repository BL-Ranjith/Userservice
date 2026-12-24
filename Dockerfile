# Stage 1: Build JAR
FROM maven:3.9.6-eclipse-temurin-17 AS build
WORKDIR /app
ENV MAVEN_OPTS="-Djava.net.preferIPv4Stack=true"
COPY pom.xml .

# Use Google's Maven Central mirror to avoid HTTP 429 rate-limits on Render shared IPs
RUN mkdir -p /root/.m2 && printf '<settings><mirrors><mirror><id>google-maven-central</id><mirrorOf>central</mirrorOf><url>https://maven-central.storage-download.googleapis.com/maven2</url></mirror></mirrors></settings>' > /root/.m2/settings.xml

RUN mvn dependency:go-offline -B -Dmaven.artifact.threads=2
COPY src ./src
RUN mvn clean package -DskipTests -B -Dmaven.artifact.threads=2

# Stage 2: Run JAR
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8082
ENTRYPOINT ["java", "-jar", "app.jar"]
