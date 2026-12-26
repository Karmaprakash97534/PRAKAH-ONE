# Products & Stock Module

The authenticated Products API supports product creation, listing, name search, editing and deletion.

## Endpoints

All routes require `Authorization: Bearer <token>`.

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/api/products` | List products for signed-in account |
| GET | `/api/products?search=wire` | Search product names |
| POST | `/api/products` | Create a product |
| PUT | `/api/products/{id}` | Update an owned product |
| DELETE | `/api/products/{id}` | Delete an owned product |

## Example request

```json
{
  "sku": "WIRE-001",
  "productName": "Copper Wire 1.5mm",
  "category": "Electrical",
  "unit": "roll",
  "purchasePrice": 850.00,
  "sellingPrice": 1050.00,
  "stockQuantity": 24,
  "lowStockThreshold": 5
}
```

SKU is unique per account. Prices are decimal amounts with two fractional digits; stock and low-stock threshold cannot be negative. The API computes the low-stock flag when returning a product.

The owner account is resolved from the JWT principal. The client cannot set an owner ID, and all list, edit and delete operations are scoped to that owner.

## Database

Run the updated `database/schema.sql` against the `prakash_one` database. It creates the products table and indexes for account ownership and SKU lookup. The `CREATE TABLE/INDEX IF NOT EXISTS` statements are safe to rerun.

This is an MVP stock register. It does not yet maintain a stock movement ledger, purchase receipts, sales deductions, barcode support, or audit history. Those should be added before relying on it for financial inventory reconciliation.
