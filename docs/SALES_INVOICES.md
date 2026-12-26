# Sales & Invoices

## Overview
The Sales module records completed sales for the authenticated business account. It uses the selling price saved in the product catalogue (the browser cannot override prices), validates available stock, and reduces inventory in the same database transaction.

## API
All routes require a valid JWT bearer token.

- GET /api/sales — list invoices for the signed-in account, newest first.
- GET /api/sales/{id} — read one account-owned invoice with its line items.
- POST /api/sales — create an invoice and deduct stock.

Example request:

    {
      "customerId": 12,
      "items": [
        { "productId": 4, "quantity": 2 },
        { "productId": 7, "quantity": 1 }
      ]
    }

For a walk-in customer, omit customerId or send null. Prices and totals are calculated by the API using current product selling prices. The MVP does not yet apply tax, discounts, payments, refunds, or invoice PDF generation.

## Inventory safety
The API locks selected product rows in ascending ID order, checks ownership and stock, and writes the invoice, stock deductions, and negative stock-movement records in one transaction. If any item is invalid or out of stock, the entire sale is rolled back. The stock movement note includes the invoice number.

## Database
Run the Sales & Invoice section appended to database/schema.sql against the prakash_one PostgreSQL database before using these endpoints.
