# Gemkora

Phase 2 storefront and catalog API. The frontend uses Next.js App Router, React and TypeScript. The backend uses Java 21, Spring Boot, PostgreSQL, Spring Data JPA and Flyway.

## Local setup

Requirements: Java 21, Node.js 20.9+ and npm. The Maven Wrapper downloads Maven 3.9.9 on first use. Docker Desktop must be running for the bundled PostgreSQL container.

1. Start PostgreSQL from the repository root: `docker compose up -d`
2. Start the API from the repository root: `.\mvnw.cmd spring-boot:run` on Windows or `./mvnw spring-boot:run` on macOS/Linux.
3. In `frontend/`, copy `.env.example` to `.env.local` and set `NEXT_PUBLIC_API_BASE_URL` and `API_BASE_URL` if needed.
4. In `frontend/`, run `npm install` then `npm run dev`.
5. Open `http://localhost:3000`. API docs are at `http://localhost:8080/swagger-ui/index.html`.

Create a production build with `npm run build` in `frontend/`; serve it with `npm start`.

Run backend tests with `.\mvnw.cmd test` on Windows or `./mvnw test` on macOS/Linux.

Frontend scripts: `npm run dev`, `npm run typecheck`, `npm run build` and `npm start`. Public API URLs are set in `frontend/.env.local` with both `NEXT_PUBLIC_API_BASE_URL` (browser requests) and `API_BASE_URL` (server rendering). See `.env.example` for the local defaults.

Flyway creates the catalog/category/inventory schema and inserts a small development catalog on a fresh database. Override the database connection with `DB_URL`, `DB_USERNAME` and `DB_PASSWORD`. Do not use the bundled development credentials outside local development.

## Admin catalog management

The admin console is available at `http://localhost:3000/admin/login`. It uses Spring Security sessions and an HttpOnly `JSESSIONID` cookie; state-changing requests require a CSRF token. There is no public admin signup. The backend creates the initial ADMIN account only when both bootstrap environment variables are set:

```powershell
$env:GQ_ADMIN_USERNAME = 'store-owner'
$env:GQ_ADMIN_PASSWORD = Read-Host 'Enter a unique password (12+ characters)'
.\mvnw.cmd spring-boot:run
```

The username and password are read at backend startup; passwords are BCrypt encoded. Restarting the backend after changing these variables updates the local bootstrap account. Set `SESSION_COOKIE_SECURE=true` behind HTTPS and set `FRONTEND_ORIGINS` to the exact comma-separated production storefront origins. Do not expose the backend or use development DB credentials on the public internet.

Admin routes: `/admin`, `/admin/products`, `/admin/products/new`, `/admin/products/{id}/edit`, `/admin/categories`, `/admin/inventory` and `/admin/media`.

Admin APIs (all require role `ADMIN`, except login and CSRF bootstrap): `POST /api/admin/auth/login`, `POST /api/admin/auth/logout`, `GET /api/admin/auth/me`, `GET /api/admin/dashboard`, product list/details at `/api/admin/products`, category management at `/api/admin/categories`, stock changes/history at `/api/admin/inventory/{productId}/adjust` and `/api/admin/inventory/{productId}/history`, and media config/signature/registration at `GET /api/admin/media/config`, `POST /api/admin/products/{productId}/media/signature`, and `POST /api/admin/products/{productId}/media/register`. Media can also be uploaded directly to local development storage through `POST /api/admin/products/{productId}/media/upload`. Media ordering, primary-image selection, removal, and certificate access are admin-only. Product writes use the existing `/api/products` endpoints, now restricted to ADMIN. Category deletion is a safe deactivation; products remain assigned. Product deletion from the console archives it as a draft. Inventory adjustments are transactional, locked, reasoned and actor-audited; product stock is not directly overwritten during edits.

Product media files are stored in Cloudinary when configured; only URLs, asset IDs and metadata are stored in PostgreSQL. For local development without Cloudinary, uploads are validated by the backend and written under `uploads/media/` (override with `MEDIA_LOCAL_DIR`). Set `MEDIA_PUBLIC_BASE_URL` when the API is behind a proxy or uses a non-local public hostname. Images, videos and PDF certificates are limited to 20 MB. Local certificates require an admin session. Cloudinary certificates use authenticated delivery; their document URL is withheld from public product responses and admins get a short-lived download URL.

To enable Cloudinary, configure these environment variables in the backend process environment (never in frontend `.env.local`): `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, and `CLOUDINARY_API_SECRET`. Then restart the backend. The admin media editor obtains a signed upload authorization from Spring Boot and uploads directly to Cloudinary; the API secret never reaches the browser. If any Cloudinary variable is absent, the admin editor uses local development storage instead.

In the Cloudinary console, use a standard Cloudinary product environment, keep the API secret private, and do not create an unsigned upload preset for these folders. No preset is required by the current signed upload flow. Configure account-level upload limits and retention appropriate to your plan; application uploads accept JPEG, PNG, WebP, GIF, MP4, WebM, MOV and PDF, up to 20 MB. Certificate PDFs are uploaded with authenticated delivery. Existing certificates are migrated as private by default. Flyway V7 adds media metadata and indexes without resetting products or inventory. Do not modify previously applied migrations.

For a local backend run in PowerShell, set the three Cloudinary variables in the same shell, then run `./mvnw.cmd spring-boot:run` (or use the packaged JAR). For the packaged JAR, run `java -jar target/gemsquora-api-0.0.1-SNAPSHOT.jar`; first set `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, and `CLOUDINARY_API_SECRET` in that process environment. Keep existing database/admin environment variables intact. The frontend requires no Cloudinary configuration and remains at `http://localhost:3000`; the API default is configured through the existing frontend API base URL variables.

V7 migration verification requires the configured PostgreSQL instance to be running. `docker compose up -d` starts the repository's development database; do not run destructive reset commands against a database containing store data.

The admin editor supports INR, USD, EUR, GBP and AED catalog prices. Currency conversion and payment settlement are not included in this catalog-management milestone.

### Inventory reservations

Flyway V6 adds sold counters and `inventory_reservations`. New unique-item products default to one unit and always track stock. Admin stock adjustments cannot reduce on-hand quantity below the active reserved amount. The inventory dashboard shows on-hand, reserved, available and sold quantities, product/variant SKUs, tracking state, low-stock state, search, type/status filters, sorting, pagination and movement history.

- `POST /api/inventory/reservations` creates an idempotent 15-minute stock hold. JSON: `{ "productId": 42, "variantId": null, "quantity": 1, "idempotencyKey": "client-generated-unique-key" }`. It is CSRF protected and available to the storefront; available stock is checked under a database row lock.
- `POST /api/admin/inventory/reservations/{reservationId}/confirm` confirms a hold, decrements stock once, increments sold quantity and records a stock movement. Repeated confirmation is idempotent.
- `POST /api/admin/inventory/reservations/{reservationId}/release` releases a hold. Active holds also expire after 15 minutes and are released by a scheduled job.
- `GET /api/admin/inventory/{productId}/history` returns product and variant stock movement records.

The cart offers a temporary stock reservation action as a checkout foundation. It does not create an order or charge payment; customer checkout, payment failure callbacks and order lifecycle integration remain future work. A reservation can be confirmed only by an authorized admin API until the order service exists.

## Public API

- `GET /api/products`: paginated active products. Parameters: `q`, `category`, `type`, `minPrice`, `maxPrice`, `shape`, `color`, `variety`, `featured`, `page`, `size` (max 100), `sort` (`featured`, `price`, `name`, `createdAt`) and `direction` (`asc` or `desc`). Defaults: page 0, size 12, newest first.
- `GET /api/products/{id}` and `GET /api/products/slug/{slug}`: active product details, including category, specifications, media, certificates, variants and available quantity.
- `GET /api/categories`: flat category list with `parentId` and `parentSlug` for hierarchy.

The Next.js storefront calls these through the typed client in `frontend/src/lib/api/client.ts`. Initial catalog data is fetched in server components; filters, cart, wishlist and variant selection use client components. Cart and wishlist are stored in browser local storage. Checkout, customer authentication, payment processing and shipping are not implemented. Catalog write APIs are restricted to authenticated ADMIN sessions.

Storefront routes: `/` (home/catalog), `/categories/{slug}` (category catalog) and `/products/{slug}` (product detail with dynamic metadata).

## Next development milestone

Next recommended milestone: customer accounts, address book and server-backed cart/order APIs, followed by checkout and payment integration.
