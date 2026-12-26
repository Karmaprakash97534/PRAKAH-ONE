# Prakash One deployment guide

This guide prepares a staging deployment. A green CI build is not proof that the application is production-ready. Do not onboard real customer data until the security and operations checklist below is complete.

## 1. Create the Render services

A Render Blueprint is included at the repository root as `render.yaml`.

1. Sign in to Render and choose **New → Blueprint**.
2. Connect `Karmaprakash97534/PRAKAH-ONE` and select the `main` branch.
3. Review the Blueprint resources: PostgreSQL database `prakash-one-db` and Docker web service `prakash-one-api`.
4. Before deploying the API, set the service's `DB_URL` to the JDBC form of the database's **internal** connection details: `jdbc:postgresql://HOST:PORT/DATABASE`. Use the internal hostname, port, and database name shown in the Render database dashboard. Do not paste a plain `postgres://` URL into `DB_URL`.
5. Set `JWT_SECRET` to a Base64-encoded random key of at least 32 bytes. Generate it on a trusted machine with `openssl rand -base64 32`.
6. Set `CORS_ALLOWED_ORIGINS` temporarily to the exact Vercel frontend origin after Vercel has created it (for example, `https://your-project.vercel.app`). Do not include a trailing slash.
7. Deploy the Blueprint. Render supplies `DB_USERNAME` and `DB_PASSWORD` from the managed database.

Never put credentials in GitHub source files, Docker build arguments, or public logs. Keep database credentials and JWT secrets in Render's environment/secret settings.

## 2. Apply the database schema

The application uses `spring.jpa.hibernate.ddl-auto=none`; tables must be created from the checked-in schema.

1. Open the Render PostgreSQL database and use its connection details or supported shell/client connection.
2. Apply the complete `database/schema.sql` file to the new database.
3. Confirm the schema tables and indexes exist before testing registration.

Enable automated backups and restrict database network access to the backend service where supported. Review the selected Render database plan's pricing, storage, and expiry/retention limits before using it beyond staging.

## 3. Verify the backend

The Dockerfile is `backend/Dockerfile`; the service listens on port `8080`.

After deployment, verify `GET https://YOUR-API-HOST/api/health` returns a healthy response. Check Render logs for startup/database errors. Do not expose database diagnostics publicly; use `/api/health/database` only from an appropriately protected environment if enabled.

## 4. Deploy the frontend to Vercel

1. Sign in to Vercel and choose **Add New → Project**.
2. Import `Karmaprakash97534/PRAKAH-ONE`.
3. Set **Root Directory** to `frontend`.
4. Use the Vite framework preset, build command `npm run build`, and output directory `dist`.
5. Add environment variable `VITE_API_BASE_URL` with the deployed Render API origin, for example `https://your-api.onrender.com` (no trailing slash).
6. Deploy and copy the exact Vercel production origin.
7. Return to Render and set `CORS_ALLOWED_ORIGINS` to that exact origin, then redeploy the backend if required.

The Vite environment variable is embedded at build time; changing it in Vercel requires a new frontend deployment. The repository includes `frontend/vercel.json` for SPA route fallback.

## 5. Staging smoke test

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

## 6. Before production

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
