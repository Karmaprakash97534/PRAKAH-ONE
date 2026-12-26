# Stock Adjustments & Movement History

The stock register supports auditable manual stock corrections. These endpoints require a valid JWT bearer token.

## Adjust stock

`POST /api/products/{id}/stock-adjustments`

Example: increase stock by 12:

```json
{
  "quantityChange": 12,
  "note": "Opening stock correction"
}
```

Example: reduce stock by 3:

```json
{
  "quantityChange": -3,
  "note": "Damaged items"
}
```

The API records the previous quantity, signed quantity change, resulting quantity, note, account and timestamp. Product quantity and movement record are written in one transaction. A zero adjustment or a result below zero is rejected.

## View movement history

`GET /api/products/{id}/stock-movements`

Returns the signed-in account's movements for that product, newest first. Product ownership is checked before history is returned.

This is a manual adjustment ledger only. Sales and purchase workflows must later create their own movements rather than directly changing the product quantity.
