# Prakash One Backend

Java + Spring Boot REST API for Prakash One.

## Requirements
- JDK 17 or newer (Java 18 is compatible)
- Maven 3.8+
- PostgreSQL 14 or newer

## Create the local database
In pgAdmin Query Tool (connected to the default postgres database), run:

```sql
CREATE DATABASE prakash_one;
```

Then open Query Tool for the new `prakash_one` database and run the SQL in `database/schema.sql`.

## Run on Windows CMD
Set your PostgreSQL password only in the current CMD window (replace the placeholder locally):

```cmd
set DB_USERNAME=postgres
set DB_PASSWORD=YOUR_LOCAL_POSTGRES_PASSWORD
cd %USERPROFILE%\Desktop\PRAKAH-ONE\backend
mvn spring-boot:run
```

Do not paste your password into chat or commit it to GitHub.

Health check: http://localhost:8080/api/health  
Database connectivity check: http://localhost:8080/api/health/database

The database check runs `SELECT current_database()` and returns `UP` only when the application can query PostgreSQL. It never returns credentials or raw database errors.

## Current status
PostgreSQL driver and JPA connection configuration are added. The initial businesses and customers schema is provided. Signup/login, password hashing, authorization, tenant isolation, and business APIs are not implemented yet. Do not use this starter as a production authentication service.
