# PostgreSQL setup and verification

This guide prepares the local database. It does not provision a hosted database.

## 1. Create and initialize the database

In pgAdmin Query Tool connected to the default `postgres` database, run:

```sql
CREATE DATABASE prakash_one;
```

Connect Query Tool to `prakash_one` and execute the complete `database/schema.sql` file from this repository. Hibernate is configured with `ddl-auto=none`; the schema must be applied before using the API.

The schema also creates case-insensitive unique indexes for account emails and product SKUs. If this is an older database and index creation reports duplicate values, inspect and resolve them before rerunning the schema:

```sql
SELECT LOWER(email), COUNT(*) FROM app_users GROUP BY LOWER(email) HAVING COUNT(*) > 1;
SELECT owner_user_id, LOWER(sku), COUNT(*) FROM products
GROUP BY owner_user_id, LOWER(sku) HAVING COUNT(*) > 1;
```

Do not delete existing accounts or products blindly; decide how to merge any duplicates first.

## 2. Configure Windows CMD environment

Run these in the same CMD window used to start the backend. Replace the password with your own PostgreSQL password:

```cmd
set DB_URL=jdbc:postgresql://localhost:5432/prakash_one
set DB_USERNAME=postgres
set DB_PASSWORD=YOUR_LOCAL_POSTGRES_PASSWORD
openssl rand -base64 32
set JWT_SECRET=PASTE_GENERATED_BASE64_KEY
```

The generated Base64 JWT key must decode to at least 32 bytes. Keep all credentials private; never commit them.

## 3. Start and check the API

```cmd
cd backend
mvn spring-boot:run
```

- API health: `http://localhost:8080/api/health`
- PostgreSQL health: `http://localhost:8080/api/health/database`

The database endpoint should return `"status":"UP"`. If it returns `DOWN`, verify PostgreSQL is running, database/schema are present, and environment variables were set in the same terminal.

## 4. Verify signup and login

Use Postman or another API client. Register with `POST http://localhost:8080/api/auth/register`:

```json
{
  "ownerName": "Test Owner",
  "businessName": "Test Store",
  "email": "owner@example.com",
  "password": "Use-A-Strong-Test-Password"
}
```

Expected first response: `201 Created` and an `accessToken`. Use a unique email for each test. Then call `POST http://localhost:8080/api/auth/login` with the same credentials. Verify the token using `GET http://localhost:8080/api/auth/me` and header `Authorization: Bearer YOUR_ACCESS_TOKEN`.

Use test data only. Do not share passwords, tokens, or database credentials.

## 5. Hosting environment variables

Configure these securely in your hosting provider:

- `DB_URL`: hosted PostgreSQL JDBC URL
- `DB_USERNAME` and `DB_PASSWORD`: database credentials
- `JWT_SECRET`: Base64 random key of at least 32 bytes
- `CORS_ALLOWED_ORIGINS`: exact trusted frontend origins, comma-separated

GitHub Actions currently builds the frontend and backend; it does not provision a database, apply schema migrations, or deploy the service.
