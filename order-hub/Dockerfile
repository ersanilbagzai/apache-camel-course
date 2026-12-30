# Build the jar first: ./mvnw package
FROM eclipse-temurin:21.0.13.1_2-jre
WORKDIR /app
COPY target/order-hub-1.0.0.jar app.jar
EXPOSE 8080 9876
ENTRYPOINT ["java", "-jar", "app.jar"]
