# Prakash One — Architecture (Proposed)

## 1. Architecture style

Start with a modular monolith. It is simpler to build, test, deploy, and operate than microservices for an early-stage product. Keep module boundaries clear so components can be separated later if scale and operational needs justify it.

## 2. High-level components

- React + TypeScript web client
- Java + Spring Boot REST API
- PostgreSQL relational database
- Object storage for generated documents (when required)
- Email provider for verification and notifications (provider to be selected)
- CI workflow for build and automated tests

## 3. Backend modules

- identity: authentication and authorization
- tenancy: business workspaces and tenant context
- customers: customer records
- catalog: products, categories, SKUs
- inventory: stock balances and stock movements
- sales: quotations and orders
- billing: invoices and document generation
- reporting: summary queries

## 4. Data isolation

Every tenant-owned table must include a tenant/workspace identifier. The API must derive tenant context from the authenticated identity and verify membership and role on every request. Never trust a tenant ID supplied by the browser as authorization.

Add automated tests proving that Tenant A cannot read, update, or delete Tenant B data. Consider PostgreSQL row-level security as an additional defense after careful design and testing.

## 5. Initial data model

- tenants(id, name, business_type, created_at)
- users(id, email, password_hash, created_at)
- tenant_memberships(id, tenant_id, user_id, role, status)
- customers(id, tenant_id, name, phone, email, address, notes, archived_at)
- products(id, tenant_id, sku, name, category, unit, selling_price, reorder_level, archived_at)
- stock_movements(id, tenant_id, product_id, quantity_delta, reason, created_by, created_at)
- quotations(id, tenant_id, customer_id, quote_number, status, subtotal, tax_total, grand_total, created_at)
- quotation_items(id, tenant_id, quotation_id, product_id, description, quantity, unit_price, tax_rate)
- orders(id, tenant_id, customer_id, quotation_id, order_number, status, grand_total, created_at)
- invoices(id, tenant_id, order_id, invoice_number, issue_date, due_date, total_amount, document_key)

Use UUID primary keys, appropriate decimal types for money, foreign keys, indexes, and database migrations. Final schema requires review before implementation.

## 6. API conventions

- Version routes under /api/v1.
- Use JSON request and response bodies.
- Validate all input on the server.
- Return consistent error responses.
- Document endpoints using OpenAPI.
- Apply pagination and filtering to list endpoints.
- Use transactions for stock and order operations.

## 7. Security baseline

- Adaptive password hashing; never store plaintext passwords.
- HTTPS in production.
- Role-based access control.
- Tenant isolation on every data access.
- Rate limiting for authentication endpoints.
- Secure CORS and cookie/token configuration.
- Secrets stored in environment/secret manager, never in Git.
- Audit sensitive actions.
- Dependency updates and security scanning.

## 8. Quality strategy

- Backend unit tests: JUnit.
- API/integration tests: Spring Boot test support.
- API exploration: Postman.
- Browser end-to-end tests: Playwright.
- CI: build and run tests on each pull request.

## 9. Deployment

Use separate development, staging, and production environments. Run database migrations as a controlled deployment step. Configure backups, monitoring, alerting, and restore drills before accepting business-critical production data.
