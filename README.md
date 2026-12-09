# Scalable E-Commerce Backend

Event-driven e-commerce backend built with **Java 21, Spring Boot 3, Kafka, Redis and PostgreSQL**.
Seven microservices plus an API gateway, each service with its own database, coordinated by a **choreographed Saga** over Kafka.
Everything runs locally with Docker Compose, no cloud account or paid service required.

## Architecture

```mermaid
flowchart LR
    C[Client] --> GW[API Gateway<br/>routing, rate limit, circuit breaker]
    GW --> U[User Service] --- UDB[(users DB)]
    GW --> P[Product Service] --- PDB[(products DB)]
    P --- R[(Redis)]
    GW --> CA[Cart Service] --- R
    GW --> O[Order Service] --- ODB[(orders DB + outbox)]
    GW --> I[Inventory Service] --- IDB[(inventory DB)]
    GW --> PAY[Payment Service] --- PADB[(payments DB)]
    O -. REST .-> P
    O -. REST .-> CA
```
```mermaid
flowchart LR
    O[Order Service] -->|order.created| I[Inventory Service]
    I -->|inventory.reserved| PAY[Payment Service]
    I -->|inventory.rejected| O
    PAY -->|payment.completed, payment.failed| O
    PAY -->|payment.refunded| O
    O -->|order.cancelled| I
    O -->|order.confirmed, order.cancelled| N[Notification Service]
    N --> M[SMTP / MailHog]

```

### Order saga (choreography)

```
Order      --order.created-------->  Inventory   reserve stock (all-or-nothing, row locks)
Inventory  --inventory.reserved--->  Payment     charge provider (retry + circuit breaker)
Payment    --payment.completed---->  Order       CONFIRMED  (+ Inventory commits stock)
                                                 --order.confirmed--> Notification (email)

Failure paths (compensation):
Inventory  --inventory.rejected--->  Order       CANCELLED
Payment    --payment.failed------->  Order       CANCELLED --order.cancelled--> Inventory releases stock + Notification
Refund:    POST /api/payments/orders/{id}/refund -> payment.refunded -> Order REFUNDED + Inventory restocks + email
```

| Service | Port | Responsibility | Storage |
|---|---|---|---|
| api-gateway | 8080 | Single entry point, Redis rate limiting, circuit breaker + fallback | Redis |
| user-service | 8081 | Registration, login, JWT, roles (CUSTOMER / ADMIN) | PostgreSQL |
| product-service | 8082 | Catalog, search, filtering, pagination, sorting, Redis cache | PostgreSQL + Redis |
| cart-service | 8083 | Add / remove / update, persistent cart with 7-day TTL | Redis hashes |
| order-service | 8084 | Checkout from cart, validation, status, history, saga participant, transactional outbox | PostgreSQL |
| inventory-service | 8085 | Stock, reservations, commit / release / restock | PostgreSQL |
| payment-service | 8086 | Payment, status, failure handling, refunds | PostgreSQL |
| notification-service | 8087 | Kafka consumers, email, non-blocking retry, dead-letter topics | - |

## Run locally

Requirements: JDK 21, Maven 3.9+, Docker.

```bash
# Option A - everything in Docker (first build takes a few minutes)
docker compose --profile apps up --build -d

# Option B - infrastructure in Docker, services from your IDE / terminal
docker compose up -d
mvn clean install -DskipTests
mvn -pl services/user-service spring-boot:run      # repeat for each service
```

Stop and start again without losing data (use the same profile you started with):

```bash
docker compose --profile apps stop
docker compose --profile apps start
```

Do not use `docker compose down -v` unless you want to wipe the database.

| URL | What |
|---|---|
| http://localhost:8080 | API gateway (single entry point for all API calls) |
| http://localhost:808x/swagger-ui.html | Swagger UI of an individual service (x = 1..6) |
| http://localhost:8090 | Kafka UI (topics, retry topics, `.DLT`) |
| http://localhost:8025 | MailHog (emails sent by notification-service) |
| http://localhost:9090 | Prometheus (targets: `/targets`) |
| http://localhost:3000 | Grafana (admin / admin), dashboard "E-Commerce Platform Overview" |

Demo admin (created on startup, local development only): `admin@example.com` / `Admin12345!`.
Seed data: 3 categories, 6 products and matching stock.

Run the unit tests with:

```bash
mvn verify
```

## Trying the API with Bruno

The `bruno/` folder contains a [Bruno](https://www.usebruno.com/) collection with ready-made requests (Bruno is a free, open-source API client; requests are stored as plain files, so they live in Git next to the code).

1. Install Bruno and start the system (see above).
2. In Bruno choose **Open Collection** and select the `bruno/` folder.
3. Select the **local** environment in the top-right corner. It defines `host = http://localhost:8080`.
4. Run the requests in order:
   - `Register`, then `Login`. The login request stores the JWT in the `token` variable (Post Response var `res.body.accessToken`), and the collection-level **Bearer Token** auth `{{token}}` attaches it to every other request automatically.
   - `Products` (public) to browse the catalog with search, filters, pagination and sorting.
   - `Add to cart`, `Cart`, then `Checkout`. The order is returned as `PENDING`; the saga finishes asynchronously, so call `Order status` after a second or two to see `CONFIRMED`. Checkout stores `orderId` for the following requests.
   - `Payment status`, `Refund`, and `Order history`.
   - `Me` returns the profile and roles of the logged-in user.
5. The `Admin` folder has its own login (`adminToken`) and requests that require the ADMIN role: list users, change roles, set stock, create / update / delete products and categories. The same calls with a customer token return `403`.

Failure scenarios worth trying:

- **Out of stock**: add 10x "Clean Code" (only 5 in stock), then checkout. The order ends `CANCELLED`.
- **Payment declined**: a cart total above 5000 (for example 5 laptops). Stock is reserved, the payment fails, the stock is released and the order ends `CANCELLED`.
- **Transient provider errors**: 10 % of mock gateway calls time out. Watch retries and the circuit breaker in logs and Grafana (`payment.mock.transient-failure-rate`).
- **Poison message**: run `docker compose stop mailhog` and confirm an order. The notification goes through the `*-retry-*` topics and ends in `*-dlt` (visible in Kafka UI). Start MailHog again afterwards.
- **Dependency down**: stop product-service. Add-to-cart and checkout answer 503 quickly instead of hanging.

## What this project demonstrates

| Topic | Where |
|---|---|
| **Clean code / SOLID** | Layered packages (web -> service -> repository -> domain); rich domain model with guarded state transitions (`CustomerOrder`, `Payment`, `InventoryItem`); `PaymentGateway` port with a swappable adapter (DIP / OCP); single-purpose classes (SRP); shared contracts in `common-events`; uniform RFC 7807 errors |
| **Database design** | Database per service; Flyway migrations; FK, CHECK and UNIQUE constraints (e.g. one payment per order, one reservation per order+product); partial index for the outbox, composite index for order history, functional index for product search; soft delete for products |
| **Distributed communication** | Async events over Kafka (typed JSON contracts) and sync REST with timeouts; Saga with compensation; transactional outbox; idempotent consumers; ordered row locking to avoid deadlocks |
| **Failure handling** | Resilience4j retry + circuit breaker (service clients, payment gateway, gateway routes with fallback); consumer retry -> `.DLT`; non-blocking retry topics in notification; optimistic locking (`@Version`); idempotent refund |
| **Performance** | Redis product cache with TTL and eviction; Redis-only cart; paginated queries with bounded page size; `@EntityGraph` against N+1; summary DTOs for lists; Redis token-bucket rate limiting; no remote calls inside DB transactions |
| **Security** | Stateless JWT, role-based access (`@PreAuthorize`), BCrypt, ownership checks (404 instead of 403 to avoid leaking resources), same error for unknown user / wrong password |
| **Operations** | Parametrised multi-stage Dockerfile (non-root runtime), Docker Compose for the whole stack, health checks, Prometheus metrics and a Grafana dashboard |


