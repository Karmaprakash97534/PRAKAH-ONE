# Prakash One

**One Platform. Every Business.**

Prakash One is a business management SaaS for small and medium businesses, starting with Indian retailers, electrical and lighting shops, wholesalers, and suppliers.

## MVP scope

- Business owner registration and secure sign-in
- Customer management
- Product catalogue and inventory tracking
- Quotations, sales orders, and invoices
- Basic sales and inventory reports

## Technology

- Frontend: React, TypeScript, Vite
- Backend: Java 17+, Spring Boot 3.4.2, Spring Security, JWT
- Database: PostgreSQL
- API: REST
- Quality: Maven build and GitHub Actions CI

## Repository layout

```text
frontend/       React web application
backend/        Spring Boot REST API
database/       PostgreSQL schema
docs/           Requirements, architecture and roadmap
.github/        CI workflows
```

## Implemented in this repository

- Responsive dashboard shell and workspace navigation
- Business owner registration and sign-in API
- BCrypt password hashing and JWT bearer authentication
- Protected `GET /api/auth/me` profile endpoint
- PostgreSQL schema for application user accounts
- Frontend registration/login form connected to the API
- GitHub Actions builds for backend and frontend

## Local development

See [backend setup and API instructions](backend/README.md). For the frontend:

```cmd
cd frontend
npm install
npm run dev
```

Set `VITE_API_BASE_URL` to the Spring Boot API URL if it is not `http://localhost:8080`.

## Security and release status

This is an MVP development project, not a production-ready SaaS. Tenant-scoped data authorization, email verification, password reset, refresh-token rotation/revocation, rate limiting, production CORS/HTTPS, and end-to-end security tests are still required before real customer data is used.

Never commit passwords, signing keys, API tokens, or customer data.
