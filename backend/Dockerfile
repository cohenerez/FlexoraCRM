FROM maven:3.9.8-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml ./pom.xml
COPY backend/pom.xml ./backend/pom.xml
COPY frontend/pom.xml ./frontend/pom.xml
COPY database/pom.xml ./database/pom.xml
COPY backend/src ./backend/src
RUN mvn -B -pl backend -am clean package -DskipTests

FROM eclipse-temurin:21
COPY --from=build /app/backend/target/backend-0.0.1-SNAPSHOT.jar /app.jar
ENTRYPOINT ["java","-jar","/app.jar"]
