# Prakash One Backend

Java 17+ (Java 18 compatible), Spring Boot 3.4.2, Spring Security, JWT, JPA and PostgreSQL.

## 1. Create the database

In pgAdmin Query Tool connected to the default `postgres` database:

```sql
CREATE DATABASE prakash_one;
```

Open Query Tool for `prakash_one` and run the complete `database/schema.sql` file from the repository root. This creates the business/customer foundation and the `app_users` authentication table.

## 2. Configure secrets on Windows CMD

Set these only in your local terminal. Do not commit or share the values.

```cmd
set DB_USERNAME=postgres
set DB_PASSWORD=YOUR_LOCAL_POSTGRES_PASSWORD
```

Generate a strong Base64 JWT signing key with OpenSSL, then set the generated value locally:

```cmd
openssl rand -base64 32
set JWT_SECRET=PASTE_THE_GENERATED_VALUE_HERE
```

## 3. Run the API

```cmd
cd backend
mvn spring-boot:run
```

Health endpoints:
- `GET http://localhost:8080/api/health`
- `GET http://localhost:8080/api/health/database`

## Authentication API

### Register a business owner

`POST /api/auth/register`

```json
{
  "ownerName": "Asha Sharma",
  "businessName": "Asha Stores",
  "email": "asha@example.com",
  "password": "Choose-a-strong-password"
}
```

### Sign in

`POST /api/auth/login`

```json
{
  "email": "asha@example.com",
  "password": "Choose-a-strong-password"
}
```

Both endpoints return a short-lived JWT access token and the user's public profile. Passwords are hashed with BCrypt. The raw password is never returned or stored.

### Get the signed-in user's profile

`GET /api/auth/me`

Send the response token in the request header:

`Authorization: Bearer YOUR_ACCESS_TOKEN`

Registration and login are public. Other API routes require a valid Bearer token. The API is configured for the local Vite development origins `http://localhost:5173` and `http://127.0.0.1:5173`.

## Important scope notes

This is the first authentication milestone, not a production launch. Before onboarding real businesses, add tenant-scoped authorization to every business/customer/product query, automated security tests, rate limiting, email verification, password reset, refresh-token rotation/revocation, HTTPS, and production CORS configuration. A valid login token alone must never grant access to another business's records.
