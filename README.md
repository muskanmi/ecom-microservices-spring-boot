# ecom-microservices-spring-boot

A multi-vendor eCommerce platform built using a microservices architecture 
with Spring Boot. The system is broken into independently deployable 
services — Auth, Catalog, Order (Cart + Coupons), Payment, Seller & Admin, 
and Notification — each with its own database, communicating via REST 
APIs and routed through a Spring Cloud Gateway.

## Features at a glance

**Shopping:** product catalogue with autocomplete search, wishlist, cart, coupons,
Stripe and Razorpay checkout, order tracking stepper, PDF invoices, customer
reviews and ratings with a "verified purchase" badge, return and refund requests.

**AI (Gemini via Spring AI):** support chatbot with real order lookups, RAG over
help articles, human-approved order cancellation; natural-language and photo
search; AI summary of product reviews; AI listing writer for sellers.

**Sellers and admins:** product management, order fulfilment, returns console
(approve with refund or reject), platform admin console.

**Platform:** API gateway with JWT, per-IP rate limiting and correlation IDs,
Swagger UI per service, Prometheus metrics, Docker for everything, CI for every
service and UI.

## Tech Stack
- Java 17, Spring Boot 3.x
- Spring Data JPA, MySQL
- Spring Security + JWT
- Spring Cloud Gateway, OpenFeign
- Razorpay & Stripe integration
- Spring AI with Gemini, OpenPDF, springdoc (Swagger), Micrometer/Prometheus
- React (Vite), Tailwind and MUI, Docker and GitHub Actions

## Architecture

All browser traffic enters through the API Gateway on port **8080**. The gateway
validates the JWT, forwards the caller's identity (`X-User-Id`, `X-User-Role`)
and a per-request `X-Correlation-Id` to the downstream service.

```mermaid
flowchart LR
    C[Customer UI :5173] --> G
    S[Seller UI :5174] --> G
    A[Platform Admin UI :5175] --> G
    G[API Gateway :8080] --> AU[Auth :8081]
    G --> CA[Catalog :8082]
    G --> OR[Order and Cart :8083]
    G --> PA[Payment :8085]
    G --> SE[Seller Admin :8087]
    NO[Notification :8086]
    AU -.Feign.-> NO
    OR -.Feign.-> CA
    OR -.Feign.-> PA
    OR -.Feign.-> NO
    PA -.Feign.-> OR
    PA -.Feign.-> NO
    SE -.Feign.-> AU
    SE -.Feign.-> CA
    SE -.Feign.-> OR
```

## AI support assistant

Signed-in customers get a big, draggable chat button on every page. It talks to `support-ai-service`
(Spring Boot 3.5, Spring AI 1.1, Google Gemini).

```mermaid
flowchart LR
    UI[Chat widget] --> GW[API Gateway]
    GW --> AI[support-ai-service]
    AI -->|ChatClient + tools| LLM[Gemini]
    AI -->|orders, cart, coupons| ORD[order-service]
    AI -->|products| CAT[catalog-service]
    AI -->|vector search| KB[(Help articles)]
    AI -->|history| DB[(MySQL)]
```

| Capability | How it works |
| --- | --- |
| Real order answers | Tool calling: `getMyOrders`, `getOrderStatus` read the customer's own orders from order-service |
| Product help | `searchProducts`, `getProductDetails` search the catalogue (in stock, cheapest first) |
| Cart and offers | `getMyCart` (totals computed in Java, not by the model), `getAvailableCoupons` |
| Policy questions (RAG) | Help articles in `src/main/resources/knowledge/*.md` are split into sections, embedded with Gemini and searched by meaning; the answer names its source article |
| Human approval | `requestOrderCancellation` only creates a confirm card. The order is cancelled when the customer presses Confirm (single use, 10 minute expiry, only for the same customer) |
| Memory | Every message is saved in MySQL (`support_chat_log`); the model sees the last 20 messages, and history reloads in the widget |
| Safety | The customer id comes from the gateway's `X-User-Id`, never from the model, so one customer cannot read another's data |

**Run it locally**
1. Get a free key at https://aistudio.google.com/apikey and put `GOOGLE_API_KEY=...` in `support-ai-service/.env`
   (it is git-ignored).
2. Set `DB_USERNAME` and `DB_PASSWORD` like for the other services (the database `support_ai_db` is created
   automatically).
3. Start `order-service`, `catalog-service`, `api-gateway`, then `support-ai-service`
   (`mvn spring-boot:run`) and the customer frontend.

The help articles in `knowledge/` are sample policies; edit them to match your business.

## Services and ports

| Service | Port | Database | Gateway routes |
|---|---|---|---|
| api-gateway | 8080 | none | entry point |
| auth-service | 8081 | `auth_service_db` | `/api/auth/**`, `/api/admin/**`, `/uploads/avatars/**` |
| catalog-service | 8082 | `catalog_db` | `/api/products/**`, `/api/wishlist/**`, `/api/categories/**`, `/uploads/**` |
| order-service | 8083 | `order_db` | `/api/orders/**`, `/api/cart/**` |
| payment-service | 8085 | `payment_db` | `/api/payments/**` |
| notification-service | 8086 | `notification_service_db` | not routed |
| seller-admin-service | 8087 | `seller_admin_db` | `/api/seller/**` |
| support-ai-service | 8088 | `support_ai_db` | `/api/support/**` |

| UI | Port |
|---|---|
| `frontend` (customer) | 5173 |
| `seller-admin-ui` | 5174 |
| `platform-admin-ui` | 5175 |

## Run everything with Docker

Only Docker is needed (no Java, Maven or MySQL on your machine):

```bash
cp .env.example .env      # then set DB_PASSWORD, JWT_SECRET, INTERNAL_SERVICE_KEY
docker compose up --build
```

| What | URL |
|------|-----|
| Customer store | http://localhost:5173 |
| Seller admin | http://localhost:5174 |
| Platform admin | http://localhost:5175 |
| API gateway | http://localhost:8080 |

Optional keys (`GOOGLE_API_KEY`, Stripe, Razorpay, mail) can stay empty; the
related features just stay disabled. Every service URL and the DB host can be
overridden with environment variables (see `docker-compose.yml`), so the same
images run locally or in the cloud.

Optional monitoring: `docker compose --profile monitoring up` starts Prometheus
(http://localhost:9090, scrapes `/actuator/prometheus` of catalog, order, payment,
notification and support-ai) and Grafana (http://localhost:3000, add Prometheus
at `http://prometheus:9090` as a data source).

API docs: every service exposes Swagger UI at `/swagger-ui.html` on its own port
(e.g. http://localhost:8082/swagger-ui.html for the catalog).

CI (`.github/workflows/ci.yml`) builds and tests every service against a real
MySQL container, builds all three UIs and validates the compose file.

## Two-factor authentication

Every account (customer, seller, platform admin) is asked for a second step after
the password. Users choose an authenticator app (TOTP, RFC 6238, shown as a QR code)
or a one-time code sent by email, and get 8 single-use backup codes at setup.

- Login returns an opaque, short-lived challenge token (never a JWT), so the gateway
  cannot accept it as a session. OTPs and backup codes are stored hashed; the TOTP
  secret is encrypted with AES-GCM. Challenges allow 5 attempts and expire in 10 minutes.
- Email codes go through the notification service (Gmail SMTP: `MAIL_USERNAME`,
  `MAIL_PASSWORD` = a Gmail App Password).
- `MFA_ENFORCED` (default `true`) turns the requirement on or off. Optional `MFA_ENCRYPTION_KEY`
  overrides the key used for TOTP secrets (falls back to `JWT_SECRET`).

## Demo data for a seller

`database/seed-seller-demo.sql` creates an approved shop with 45 products across all 14 storefront categories (3 pictures each,
low and out-of-stock items included) for a registered seller email. It is safe to re-run:

```
docker compose exec -T mysql sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD"' < database/seed-seller-demo.sql
```

## Product image storage (S3)

Seller uploads go to an **S3-compatible bucket**, never to the service's own disk, so
images survive container restarts and redeploys. The database stores only the public
image URL and browsers load images straight from the bucket/CDN.

```
Seller UI -> gateway -> catalog-service  --validate (type, 5 MB)-->  S3 bucket
                              |                                        ^
                              +-- saves URL in MySQL                   |
Customer browser  ---------------- GET image URL ----------------------+
```

- **Local:** `docker compose up` starts an `s3` container (Adobe S3Mock) with the bucket
  `ecom-products`; images open at `http://localhost:9099/ecom-products/products/<id>/<file>`.
- **AWS S3 / Cloudflare R2:** only environment variables change (`S3_ENDPOINT` for R2,
  `S3_BUCKET`, `S3_ACCESS_KEY`, `S3_SECRET_KEY`, `S3_PUBLIC_URL`). Make the bucket
  publicly readable (or put a CDN in front); keep write access private.
- `STORAGE_TYPE=local` falls back to plain disk for quick runs without Docker.
- Code: `catalog-service/.../storage/` (`ImageStorage` interface, `S3ImageStorage`,
  `LocalImageStorage`, `ImageValidator`).

## Running locally

Prerequisites: Java 17, Maven, MySQL on `localhost:3306`, Node.js 18+.

1. Create a `.env` file with `JWT_SECRET=<your secret>` in each service that
   validates tokens (the gateway and auth-service use the same secret).
2. Start each backend service from its folder with `mvn spring-boot:run`
   (databases are created automatically).
3. Start a UI from its folder with `npm install` and `npm run dev`.

## Tracing a request

Every response carries an `X-Correlation-Id` header, and the gateway logs it on
every line. Send your own `X-Correlation-Id` (8-64 characters of letters,
digits, `.`, `_`, `-`) to follow a request end to end; invalid values are
replaced with a generated UUID.
