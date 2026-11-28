# MediStock - Complete Medical Inventory Platform

MediStock is a React + Spring Boot + PostgreSQL application for pharmacies, hospitals, and clinics. It covers medicine catalogues, live inventory, suppliers, replenishment, batch expiry, alert response, analytics, audit history, reports, users, roles, and production deployment.

## Completed workflow

1. Register the first account. It becomes the initial `ADMIN`.
2. Sign in and open **Users & Roles** to promote registered staff to `PHARMACIST` or `ADMIN`.
3. Manage medicine master data and inventory.
4. Monitor operational batch stock in **Stock Tracking**.
5. Raise replenishment requests from **Reorder Center**.
6. Admin approves; Admin or Pharmacist orders and receives delivery.
7. Receipt automatically increases stock, records a movement, and refreshes alerts.
8. Daily monitoring creates or resolves low-stock, out-of-stock, and expiry alerts.
9. Use **Analytics** for category, risk, expiry, supplier, unit, and value analysis.
10. Create customer bills in **Billing**; saved sales reduce stock, write the stock-movement audit and refresh low-stock alerts.
11. Print 58 mm customer receipts from the browser print dialog.
12. Download PDF, Excel, inventory CSV, and stock-movement audit reports.

## Roles

| Capability | Admin | Pharmacist | Staff |
|---|---:|---:|---:|
| View inventory, suppliers, expiry, alerts, analytics | Yes | Yes | Yes |
| Add/edit medicines and inventory | Yes | Yes | No |
| Adjust stock | Yes | Yes | No |
| Raise stock request | Yes | Yes | Yes |
| Create/view customer bills | Yes | Yes | Yes |
| Print customer receipts | Yes | Yes | Yes |
| Approve/cancel request | Yes | No | No |
| Order/receive delivery | Yes | Yes | No |
| Resolve alerts and export server reports | Yes | Yes | No |
| Delete records and manage roles | Yes | No | No |

## Local setup on Windows

Requirements: Java 21 or 22, Node.js 22+, PostgreSQL, and port 8082 available.

Create the database in pgAdmin or psql:

```sql
CREATE DATABASE medistock;
```

In Command Prompt:

```bat
cd backend
set DB_URL=jdbc:postgresql://localhost:5432/medistock
set DB_USERNAME=postgres
set DB_PASSWORD=YOUR_POSTGRES_PASSWORD
set JWT_SECRET=replace-with-a-random-secret-at-least-32-characters
mvnw.cmd spring-boot:run
```

Open a second terminal:

```bat
cd frontend
copy .env.example .env
npm install
npm run dev
```

Open `http://localhost:5173`. The API health endpoint is `http://localhost:8082/actuator/health`.

## Docker deployment

Copy `.env.example` to `.env`, set strong values, then run:

```bash
docker compose up --build
```

Open `http://localhost:8080`. PostgreSQL data is retained in the `medistock_data` volume.

## Production environment variables

| Variable | Purpose |
|---|---|
| `DB_URL` | PostgreSQL JDBC URL |
| `DB_USERNAME` | PostgreSQL user |
| `DB_PASSWORD` | PostgreSQL password |
| `JWT_SECRET` | At least 32 random characters |
| `JWT_EXPIRATION_MS` | Token validity; default 8 hours |
| `CORS_ALLOWED_ORIGINS` | Comma-separated frontend origins |
| `EXPIRY_WARNING_DAYS` | Near-expiry window; default 90 |
| `INVENTORY_MONITOR_CRON` | Scheduled alert scan; default daily at 06:00 |
| `VITE_API_BASE_URL` | Public backend URL for a separately hosted frontend |
| `FRONTEND_URL` | Frontend redirect URL used after Google OAuth |
| `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET` | Google OAuth credentials when the `oauth` Spring profile is enabled |
| `VITE_GOOGLE_OAUTH_ENABLED` | Shows the Google sign-in button when set to `true` |

Do not commit `.env` or real passwords. Configure the same variables in Render, Railway, AWS, or another host and enable HTTPS at the platform/load-balancer layer.

## Verification

```bat
cd backend
mvnw.cmd test

cd ..\frontend
npm ci
npm run build
```

The included GitHub Actions workflow performs both backend tests and the frontend production build on pushes and pull requests.

## Main API areas

- `/api/auth` - registration and JWT login
- `/api/profile` - profile and password update
- `/api/admin/users` - Admin role management
- `/api/medicines`, `/api/inventory`, `/api/stock` - catalogue and stock
- `/api/stock-movements` - stock audit history
- `/api/billing` - create and retrieve saved customer bills
- `/api/suppliers`, `/api/stock-requests` - procurement workflow
- `/api/alerts` - low-stock, out-of-stock, expiry, and operational alerts
- `/api/analytics`, `/api/dashboard` - live metrics
- `/api/reports` - PDF, XLSX, and CSV exports
- `/actuator/health` - deployment health

Google OAuth is implemented as an optional production integration. Set `SPRING_PROFILES_ACTIVE=oauth`, supply the Google credentials, set `FRONTEND_URL`, and enable the frontend button. In-app alerts work without external accounts. SMTP email, SMS, and FCM push require verified provider accounts and are intentionally not enabled with fake secrets.

See [BILLING_AND_THERMAL_PRINTER.md](BILLING_AND_THERMAL_PRINTER.md) for the stock-request lifecycle, billing rules, receipt printing setup and API example.
