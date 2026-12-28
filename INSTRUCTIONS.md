# FoodExpress - Instructions

## 1. Prerequisites

Docker with Compose v2 and about 4 GB of free RAM. Java, Maven and Node run inside the image builds.

## 2. Start

```
cp .env.example .env          # set POSTGRES_PASSWORD and JWT_SECRET (32+ characters)
docker compose up --build
```

The first build downloads Maven and npm dependencies and takes several minutes. Startup is ordered by health checks. Wait until `docker compose ps` shows the services as healthy.

| URL | Purpose |
|---|---|
| http://localhost:3000 | Web application |
| http://localhost:8080 | API gateway |
| http://localhost:15672 | RabbitMQ UI (guest / guest) |

Stop: `docker compose down`. Stop and wipe data: `docker compose down -v` (required after upgrading from the Keycloak version, the user table changed).

## 3. Accounts

Self-registration (`/api/auth/register`) always creates a CLIENT. Other roles are created by an ADMIN (`POST /api/users`).

With `SEED_USERS=true` (set in docker-compose.yml for user-service) four demo accounts are created on first start, password `password`:

| Email | Role |
|---|---|
| client1@foodexpress.test | CLIENT |
| resto1@foodexpress.test | RESTAURANT |
| livreur1@foodexpress.test | DELIVERY |
| admin1@foodexpress.test | ADMIN |

Remove `SEED_USERS` for anything other than development.

## 4. MVP scenario (use several browser profiles or private windows)

1. resto1: tab Restaurateur, create a restaurant, open "Gerer le menu", add two dishes.
2. client1: tab Client, open the menu, add dishes, enter an address, Commander. Status PENDING.
3. resto1: in "Commandes recues", click ACCEPTED then READY. This publishes OrderReady.
4. livreur1: the delivery appears under "Livraisons disponibles" within a few seconds. Accepter, PICKED_UP, DELIVERED.
5. client1: "Mes commandes" shows DELIVERED (refresh every 5 s).
6. admin1: sees users, restaurants (activate/deactivate), orders, deliveries.

## 5. Authentication

```
POST /api/auth/register  {"email","password"(8+),"firstName","lastName","phone"}   -> 201
POST /api/auth/login     {"email","password"}                                      -> 200
```
Response: `{"accessToken","tokenType":"Bearer","expiresIn":3600,"user":{...}}`. Send `Authorization: Bearer <accessToken>` on every other call (Postman: log in once, copy the token).

Token claims: `iss=foodexpress`, `sub` (account UUID), `aud=foodexpress-api`, `roles` (one role), `email`, `exp`. Default lifetime 60 minutes (`JWT_TTL_MINUTES`); there is no refresh token, the frontend returns to the login page on 401.

## 6. API through the gateway

| Method | Endpoint | Roles |
|---|---|---|
| GET/PUT | /api/users/me | authenticated |
| GET/POST | /api/users/me/addresses | authenticated |
| GET | /api/users | ADMIN |
| POST | /api/users (create account with a role) | ADMIN |
| GET | /api/users/{id} | owner or ADMIN |
| GET | /api/restaurants?q= , /api/restaurants/{id} | authenticated |
| POST | /api/restaurants | RESTAURANT, ADMIN |
| GET | /api/restaurants/mine | RESTAURANT, ADMIN |
| GET | /api/restaurants/all | ADMIN |
| PUT | /api/restaurants/{id} | owner or ADMIN |
| PATCH | /api/restaurants/{id}/active `{"active":false}` | ADMIN |
| POST | /api/restaurants/{id}/categories, /dishes | owner or ADMIN |
| PUT/DELETE | /api/dishes/{id} | owner or ADMIN |
| PATCH | /api/dishes/{id}/availability `{"available":true}` | owner or ADMIN |
| POST | /api/orders `{"restaurantId":1,"deliveryAddress":"...","items":[{"dishId":1,"quantity":2}]}` | CLIENT |
| GET | /api/orders/my-orders, /api/orders/{id} | owner, restaurant owner, ADMIN |
| GET | /api/orders/restaurant | RESTAURANT, ADMIN |
| GET | /api/orders | ADMIN |
| PATCH | /api/orders/{id}/status `{"status":"ACCEPTED"}` | RESTAURANT (own restaurant), ADMIN |
| POST | /api/orders/{id}/cancel | order owner, only while PENDING |
| POST, GET | /api/deliveries | ADMIN |
| GET | /api/deliveries/available, /mine, /{id} | DELIVERY, ADMIN |
| PATCH | /api/deliveries/{id}/assign | DELIVERY, ADMIN |
| PATCH | /api/deliveries/{id}/status `{"status":"PICKED_UP"}` | assigned courier, ADMIN |

Order statuses: PENDING, ACCEPTED, REJECTED, PREPARING, READY, DELIVERY_ASSIGNED, DELIVERED, CANCELLED. Invalid transitions return 409.

## 7. Design decisions

- **Auth in user-service.** It stores accounts (BCrypt hashes), authenticates, and signs the JWT. This replaces the separate IAM of the original spec. If you want the IAM separated from business logic again, move `AuthController`, `AccountService`, `JwtService` into an `auth-service`: nothing else changes, since other services only need the shared secret.
- **Symmetric signing (HS256).** All services share `JWT_SECRET`, so any of them could in theory forge a token. Acceptable for this project; for stronger isolation switch to RS256 (private key in the issuer only, public key elsewhere).
- **Defense in depth.** The gateway requires a valid JWT (except `/api/auth/**`). Each service re-validates it (signature, expiry, issuer, audience), enforces roles (`@PreAuthorize`) and checks resource ownership.
- **Dapr.** Pub/Sub topics `order-created`, `order-accepted`, `order-ready`, `delivery-assigned`, `delivery-completed`; Service Invocation from Order Service to `restaurant-service` (2 s connect / 5 s read timeouts, no automatic retry). Sidecars share their service's network namespace in Compose. `/dapr/**` is open inside the service but not routed by the gateway and its port is not published.
- **Order snapshot.** `OrderItem` stores dish name and unit price at order time. The order also stores the restaurant owner's subject and name so restaurateurs can list their orders without cross-service joins.
- **Events are published after DB commit** (best effort). A broker outage at that moment loses the event; a transactional outbox is the next step. Consumers are idempotent.
- **Schema** is generated by Hibernate (`ddl-auto=update`). Use Flyway/Liquibase before production.
- **Naming.** `Restaurant.active` and `Address.defaultAddress` replace `isActive` / `isDefault` to avoid JSON property ambiguity.
- **Dev setup.** One PostgreSQL instance with four databases, default RabbitMQ credentials, token kept in sessionStorage. Harden all of it for production (HTTPS, secrets management, rate limiting on `/api/auth/login`).

## 8. Tests and CI

`mvn test` in each service (one unit test for the order state machine is included). GitHub Actions runs `mvn verify` for the five backends and the frontend build.

## 9. Known limits

- The Java services could not be compiled where this project was generated (no Maven Central access); the frontend build was verified. If `docker compose up --build` reports an error, send the log.
- Categories exist in the API but not in the UI.
- Out of scope per the spec: real payment, GPS tracking, mobile app, Kubernetes. No Postman collection.

## 10. Troubleshooting

| Symptom | Cause / fix |
|---|---|
| 401 on every call after changing `JWT_SECRET` | All services must share the same value: `docker compose up -d --force-recreate`, then log in again |
| user-service fails with "JWT_SECRET doit contenir au moins 32 caracteres" | Lengthen the secret in `.env` |
| user-service fails on a column error | Old Keycloak-era schema: `docker compose down -v` |
| Order creation returns 503 | Restaurant sidecar not ready: `docker compose logs restaurant-dapr` |
| No delivery after READY | `docker compose logs order-dapr delivery-dapr delivery-service`; check queues in the RabbitMQ UI |
| Port already in use | Change the published port in `docker-compose.yml` (and the frontend build arg `VITE_API_URL` and gateway CORS origin if you move 8080 or 3000) |
