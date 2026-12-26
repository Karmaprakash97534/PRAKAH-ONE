# Prakash One Backend

Java + Spring Boot REST API for Prakash One.

## Requirements
- JDK 17 or newer (Java 18 is compatible)
- Maven 3.8+

## Run on Windows
Open CMD in this folder and run:

```cmd
mvn spring-boot:run
```

Health check:

```
http://localhost:8080/api/health
```

Expected JSON includes `"status":"UP"`.

## Current status
The first health endpoint is implemented. Authentication, PostgreSQL persistence, tenant isolation, and business modules are not implemented yet. Do not use this starter as a production authentication service.
