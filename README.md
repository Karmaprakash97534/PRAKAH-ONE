# Prakash One

**One Platform. Every Business.**

Prakash One is a business management SaaS for small and medium businesses, starting with Indian retailers, electrical and lighting shops, wholesalers, and suppliers.

## MVP scope

- Business owner registration and secure sign-in
- Customer management (create, list, search, update, delete)
- Products & stock register with SKU, pricing, stock levels and low-stock alerts
- Product catalogue and inventory tracking (planned)
- Quotations, sales orders, and invoices (planned)
- Basic sales and inventory reports (planned)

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
docs/           Requirements, architecture, roadmap and module guides
.github/        CI workflows
```

## Implemented

- Responsive dashboard shell and workspace navigation
- Business owner registration and sign-in
- BCrypt password hashing and JWT bearer authentication
- Protected `GET /api/auth/me` profile endpoint
- Authenticated customer CRUD API with per-account ownership checks
- Authenticated product CRUD API with account-scoped SKU uniqueness and stock alerts
- Transactional stock adjustments with before/after quantities and movement history
- Sales invoices with customer/product selection, server-calculated totals, stock deduction and audit movements
- Customer management screen with add, search, edit and delete
- Products & Stock screen with purchase/selling prices and low-stock status
- Stock adjustment API and audit ledger
- Sales & Invoice API with transactional stock deduction
- PostgreSQL schema for accounts, businesses and customers
- GitHub Actions builds for backend and frontend

## Local development

Follow [backend setup and API instructions](backend/README.md), then start the frontend:

```cmd
cd frontend
npm install
npm run dev
```

Set `VITE_API_BASE_URL` to your Spring Boot API URL if it is not `http://localhost:8080`.

See the [Customer Module API and verification guide](docs/CUSTOMER_MODULE.md) and [Products & Stock Module guide](docs/PRODUCTS_MODULE.md), plus [Stock Movement guide](docs/STOCK_MOVEMENTS.md) and [Sales & Invoice guide](docs/SALES_INVOICES.md).

## Release status

This is an MVP development project, not yet a production-ready SaaS. Before onboarding real businesses, add automated end-to-end/security tests, email verification, password reset, refresh-token rotation/revocation, rate limiting, HTTPS, production CORS configuration, backups, monitoring, and a production deployment pipeline.

Never commit passwords, signing keys, API tokens, or customer data.
