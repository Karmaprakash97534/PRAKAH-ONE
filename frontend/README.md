# Prakash One — Web Frontend

React 18 + TypeScript + Vite dashboard for the Prakash One small-business management platform.

## Requirements

- Node.js 18 or newer
- npm
- Prakash One Spring Boot API running locally on port 8080
- PostgreSQL configured for the backend

## Setup (Windows CMD or PowerShell)

From the repository root:

```cmd
cd frontend
npm install
```

Create a local environment file:

```cmd
copy .env.example .env
```

The default API URL is `http://localhost:8080`. To change it, set this in `.env`:

```env
VITE_API_BASE_URL=http://localhost:8080
```

Start the development server:

```cmd
npm run dev
```

Open the local URL printed by Vite (normally `http://localhost:5173`).

## Production build

```cmd
npm run build
npm run preview
```

The build runs TypeScript checks before creating the production bundle in `dist/`.

## Main modules

- Owner registration, sign in, and team invitation acceptance
- Business dashboard and summary metrics
- Customer directory and customer management
- Product catalogue, stock quantities, and low-stock indicators
- Sales invoices, GST calculation, payment recording, and print/PDF
- Expenses, reports, team access, and business settings

## API and security notes

- Protected API requests send the access token in the `Authorization: Bearer <token>` header.
- The access token is stored in browser `sessionStorage` and cleared on sign out.
- The API must allow the frontend origin through its CORS configuration.
- Never commit real credentials or production secrets. Only expose non-secret values prefixed with `VITE_`.

See [Backend setup and API guide](../backend/README.md) for PostgreSQL, authentication, and API instructions.
