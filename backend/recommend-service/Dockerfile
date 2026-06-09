FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
COPY common ./common
COPY recommend-service ./recommend-service
COPY user-service ./user-service
COPY order-service ./order-service
COPY search-service ./search-service
COPY ad-service ./ad-service
COPY behavior-service ./behavior-service
COPY admin-service ./admin-service
COPY application ./application
RUN mvn clean package -pl recommend-service -am -DskipTests

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/recommend-service/target/*.jar app.jar
EXPOSE 0
ENTRYPOINT ["java", "-jar", "app.jar"]
