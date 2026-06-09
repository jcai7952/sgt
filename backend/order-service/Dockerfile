FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
COPY common ./common
COPY order-service ./order-service
COPY user-service ./user-service
COPY search-service ./search-service
COPY ad-service ./ad-service
COPY recommend-service ./recommend-service
COPY behavior-service ./behavior-service
COPY admin-service ./admin-service
COPY application ./application
RUN mvn clean package -pl order-service -am -DskipTests

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/order-service/target/*.jar app.jar
EXPOSE 8082
ENTRYPOINT ["java", "-jar", "app.jar"]
