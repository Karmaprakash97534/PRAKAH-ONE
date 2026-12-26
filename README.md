# Prakash One

**One Platform. Every Business.**

Prakash One is a proposed business management SaaS platform for small and medium businesses, starting with Indian retailers, electrical and lighting shops, wholesalers, and suppliers.

## Product vision

Help small businesses manage customers, products, inventory, quotations, orders, and invoices from one simple workspace.

## MVP scope

- Business registration and profile setup
- Secure sign-in and role-based access
- Customer management
- Product catalogue and SKU management
- Inventory tracking and low-stock indicators
- Quotations and sales orders
- PDF invoice generation
- Basic sales and inventory reports

## Proposed technology

- Frontend: React + TypeScript
- Backend: Java + Spring Boot
- Database: PostgreSQL
- API: REST / OpenAPI
- Testing: JUnit, Postman, Playwright
- Delivery: GitHub Actions and Docker

Technology choices may be refined during implementation.

## Repository layout

```text
frontend/       Web application
backend/        Spring Boot API
database/       Database migrations and seed data
docs/           Requirements, architecture and roadmap
testing/        Test plans and automation
```

## Development principles

- Build for real customer problems, not feature count.
- Keep each business's data isolated (multi-tenancy).
- Never commit passwords, API keys, tokens, or customer data.
- Add automated tests and documentation as features are built.
- Start with a modular monolith; split services only when justified.

## Current status

Planning and product specification. No production-ready functionality is claimed yet.

## License

License to be selected before public commercial distribution.
