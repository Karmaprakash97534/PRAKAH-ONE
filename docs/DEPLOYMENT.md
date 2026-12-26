# Prakash One deployment guide

This guide prepares a staging deployment. A green CI build is not proof that the application is production-ready. Do not onboard real customer data until the security and operations checklist below is complete.

## 1. Managed PostgreSQL

1. Create a managed PostgreSQL database named `prakash_one`.
2. Apply the complete `database/schema.sql` file to that database.
3. Keep the database URL, username, and password in the hosting provider's secret settings.
4. Enable automated backups and restrict database network access to the backend service where supported.

The application uses `spring.jpa.hibernate.ddl-auto=none`; tables must be created from the checked-in schema.

## 2. Deploy the backend container

The Dockerfile is `backend/Dockerfile`. Configure your container host to build from the repository root and use that Dockerfile. The service listens on port `8080`.

Set these environment variables in the hosting provider:

| Variable | Value |
|---|---|
| `DB_URL` | JDBC URL for managed PostgreSQL (include provider-required SSL options) |
| `DB_USERNAME` | Database username |
| `DB_PASSWORD` | Database password |
| `JWT_SECRET` | Base64-encoded random key of at least 32 bytes |
| `CORS_ALLOWED_ORIGINS` | Exact frontend origin, e.g. `https://your-app.example.com` |

Generate a JWT signing key on a trusted machine with:

```sh
openssl rand -base64 32
```

Set the generated output as `JWT_SECRET` in the host's secret manager. Never put credentials in GitHub source files, Docker build arguments, or public logs.

After deployment, verify `GET https://YOUR-API-HOST/api/health` returns a healthy response. Verify `GET /api/health/database` only from an appropriately protected environment if that endpoint exposes database diagnostics.

## 3. Deploy the frontend

1. Create a static-site project from this repository.
2. Set the project root to `frontend`.
3. Set the build command to `npm ci && npm run build`.
4. Set the publish/output directory to `dist`.
5. Set `VITE_API_BASE_URL` to the deployed backend origin (for example, `https://your-api.example.com`).
6. Add the exact deployed frontend origin to backend `CORS_ALLOWED_ORIGINS`.
7. Redeploy the backend after changing CORS settings and redeploy the frontend after changing its build-time environment variable.

The Vite environment variable is embedded at build time; changing it in a hosting dashboard requires a new frontend build.

## 4. Staging smoke test

Use a test business and non-production data:

- Open the frontend over HTTPS.
- Register a new test business account.
- Sign out and sign in again.
- Create, edit, search, and delete a test customer.
- Create a product and verify its stock value.
- Create a test invoice and verify stock and payment totals.
- Confirm a second test account cannot access the first account's records.
- Confirm requests without a token receive HTTP 401.
- Review application logs for startup errors, exposed secrets, and unexpected 5xx responses.

## 5. Before production

This repository is an MVP under development. Complete and independently verify the following before production use:

- Email verification and secure password reset.
- Short-lived access tokens plus refresh-token rotation and revocation.
- Login/register rate limiting and abuse protection.
- Security review of authorization for every tenant-scoped endpoint.
- Automated browser end-to-end tests and broader integration tests.
- Database migration/versioning strategy and tested restore procedures.
- HTTPS, secure headers, monitoring, alerting, and log redaction.
- Privacy policy, terms, data retention/deletion process, and support process.
- Production backup schedule, recovery objectives, and incident response plan.

A CI pass validates the configured build and test workflow only; it does not certify the service as secure or production-ready.
