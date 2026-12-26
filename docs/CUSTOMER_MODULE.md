# Customer Management Module

The customer module is available to authenticated workspace users.

## API

All endpoints require `Authorization: Bearer <accessToken>`.

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/customers` | List the signed-in user's customers |
| GET | `/api/customers?search=rahul` | Search customer names (case-insensitive) |
| POST | `/api/customers` | Create a customer |
| PUT | `/api/customers/{id}` | Update a customer owned by the signed-in user |
| DELETE | `/api/customers/{id}` | Delete a customer owned by the signed-in user |

### Create/update request

```json
{
  "customerName": "Rahul Sharma",
  "email": "rahul@example.com",
  "phone": "+91 98765 43210",
  "address": "Hyderabad, Telangana"
}
```

The customer name is required. Email, phone, and address are optional.

## Data isolation

Every customer record is associated with `owner_user_id`. The API derives the owner from the validated JWT identity; clients cannot choose or override the owner ID. List, update, and delete queries are scoped to the authenticated account. A customer belonging to another account is returned as not found.

## Database setup

1. Create the PostgreSQL database named `prakash_one`.
2. Run the complete `database/schema.sql` script against that database.
3. Start the backend with the database and JWT environment variables configured (see `backend/README.md`).

The schema script uses `IF NOT EXISTS` for tables/indexes and includes the ownership migration for existing databases.

## Manual verification

1. Register or sign in through the frontend.
2. Open **Customers** and create a customer.
3. Search for part of the customer's name.
4. Edit the customer and refresh the page to verify persistence.
5. Delete the customer and verify it disappears.
6. Register a second account and confirm it cannot see the first account's customers.

A green GitHub Actions build verifies compilation; it does not replace the live PostgreSQL/API checks above.
