FROM maven:3.8.4-eclipse-temurin-17
WORKDIR /app
COPY . .
RUN mvn clean package -DskipTests
EXPOSE 8086
CMD ["java", "-jar", "target/svc-miembros-0.0.1-SNAPSHOT.jar"]
