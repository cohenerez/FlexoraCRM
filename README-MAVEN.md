# Flexora CRM Maven reactor

Requirements: JDK 21, internet access for Maven/npm dependencies. Maven Wrapper uses Maven 3.9.7; frontend plugin installs Node 22.16.0 and npm 10.9.2 locally.

From the project root:

```sh
chmod +x mvnw
./mvnw clean package -DskipTests
./mvnw -pl backend -am clean package -DskipTests
./mvnw -pl frontend -am clean package
```

Backend output: `backend/target/backend-0.0.1-SNAPSHOT.jar`.
Frontend output: `frontend/build/` (separate from backend JAR).
Database is a Maven metadata module only; no SQL is run by Maven.
Run services with `docker compose up --build`.
Run backend tests with a reachable PostgreSQL database configured in `application.properties`.
Existing database initialization and credentials are unchanged.
