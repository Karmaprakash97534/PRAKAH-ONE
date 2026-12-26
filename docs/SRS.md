# Prakash One — Software Requirements Specification (MVP)

## 1. Purpose

Define the first usable release of Prakash One, a cloud business-management application for small Indian retailers and wholesalers.

## 2. Initial customer segment

Start with electrical, lighting, and hardware retailers and wholesalers. Validate the product with interviews and pilot users before expanding to other industries.

## 3. MVP goals

A business owner or staff member can:
1. Create an account and business workspace.
2. Add and manage customers.
3. Add products with SKU, price, and stock quantity.
4. Record stock movements.
5. Create quotations and convert accepted quotations into orders.
6. Generate and download invoices.
7. View basic sales and inventory summaries.

## 4. Roles

- Owner: manages workspace, users, settings, and all business records.
- Manager: manages customers, products, inventory, and sales.
- Staff: performs explicitly permitted day-to-day tasks.

Authorization must be enforced by the backend, not only hidden in the UI.

## 5. Functional requirements

### Authentication and workspace
- Email-based registration and sign-in.
- Secure password hashing.
- Each account belongs to a business workspace (tenant).
- Users can only access records belonging to their authorized tenant.
- Owner can invite or create staff accounts in a later MVP iteration.

### Customers
- Create, view, edit, search, and archive customers.
- Store name, phone, email (optional), billing address (optional), and notes.
- Validate required fields and sensible input lengths.

### Products and inventory
- Create, view, edit, search, and archive products.
- Store name, SKU, category, unit, selling price, and current stock.
- SKU must be unique within a tenant.
- Record stock adjustments with reason, quantity, timestamp, and user.
- Warn when stock is at or below a configurable threshold.

### Quotations and orders
- Create quotations for a customer with one or more line items.
- Calculate subtotal, discount, tax, and total transparently.
- Track draft, sent, accepted, rejected, and expired statuses.
- Convert an accepted quotation into a sales order without duplicating or losing line items.

### Invoices
- Generate a printable/downloadable invoice from an order.
- Use sequential invoice numbering per business, with safe concurrency handling.
- Clearly show seller and buyer details, line items, totals, and applicable tax fields.
- GST compliance and e-invoicing are not claimed until reviewed against current Indian requirements.

### Dashboard and reports
- Show sales totals for a selected period.
- Show recent orders and low-stock products.
- Provide basic product and sales reports.

## 6. Non-functional requirements

- Tenant isolation for every tenant-owned record and query.
- HTTPS in deployed environments.
- Passwords hashed using a modern adaptive password hashing algorithm.
- Server-side validation and authorization.
- Audit important business changes.
- Automated database backups and tested restore procedure before production.
- Responsive UI for desktop and mobile.
- Log errors without exposing secrets or sensitive customer information.
- Automated unit, integration, API, and end-to-end tests.

## 7. Out of scope for MVP

- Payroll and full HR suite.
- Full accounting ledger.
- Payment gateway and automatic bank reconciliation.
- AI assistant.
- Marketplace and supplier discovery.
- Multi-country tax and localization.

## 8. Acceptance criteria

- A new business can register and sign in.
- Two different businesses cannot read or modify each other's records.
- An owner can create customers and products.
- Stock changes are traceable.
- A quotation can be created and accepted.
- An order can produce a downloadable invoice.
- Invalid inputs and unauthorized requests are rejected.
- Core workflows pass automated tests.

## 9. Open decisions

- Final authentication approach and email verification provider.
- GST/tax calculation rules and professional review.
- Invoice numbering and document retention policy.
- Hosting region, backup policy, and privacy notice.
- Pilot customer feedback and pricing validation.
