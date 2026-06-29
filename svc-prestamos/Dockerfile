FROM maven:3.8.4-eclipse-temurin-17
WORKDIR /app
COPY . .
RUN mvn clean package -DskipTests
EXPOSE 8085
CMD ["java", "-jar", "target/svc-prestamos-0.0.1-SNAPSHOT.jar"]
