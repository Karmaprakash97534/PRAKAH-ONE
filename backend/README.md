# Prakash One Backend

Java 17+ (Java 18 compatible), Spring Boot 3.4.2, Spring Security, JWT, JPA and PostgreSQL.

## 1. Create the database

In pgAdmin Query Tool connected to the default `postgres` database:

```sql
CREATE DATABASE prakash_one;
```

Open Query Tool for `prakash_one` and run the complete `database/schema.sql` file from the repository root. This creates the account, business, and customer tables. The script also includes a customer ownership migration for databases created with earlier schema versions.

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

### Register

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

Both endpoints return a JWT access token and the user's public profile. Passwords are hashed with BCrypt. The raw password is never returned or stored.

### Current profile

`GET /api/auth/me`

Send the response token in the `Authorization: Bearer YOUR_ACCESS_TOKEN` header.

## Customer API

All customer endpoints require a valid Bearer token.

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/customers` | List the signed-in user's customers |
| GET | `/api/customers?search=rahul` | Search customer names |
| POST | `/api/customers` | Create a customer |
| PUT | `/api/customers/{id}` | Update an owned customer |
| DELETE | `/api/customers/{id}` | Delete an owned customer |

Example request body:

```json
{
  "customerName": "Rahul Sharma",
  "email": "rahul@example.com",
  "phone": "+91 98765 43210",
  "address": "Hyderabad, Telangana"
}
```

The API derives `owner_user_id` from the authenticated account. The client cannot choose the owner. List, update, and delete queries are scoped to that account; a record belonging to another account is not returned.

See [Customer Module API and verification guide](../docs/CUSTOMER_MODULE.md).

## Local frontend origins

The default CORS origins are `http://localhost:5173` and `http://127.0.0.1:5173`. For deployment, set `CORS_ALLOWED_ORIGINS` to a comma-separated list of exact frontend origins (scheme + hostname + optional port), for example `https://your-frontend.example.com`. Do not include paths or trailing slashes. Keep this value restricted to trusted frontend domains.

## Production readiness

A successful CI build confirms compilation, not live database connectivity or complete security. Before production, add automated integration and authorization tests, email verification, password reset, refresh-token rotation/revocation, rate limiting, HTTPS, production CORS, backups, monitoring, and operational secret management.
