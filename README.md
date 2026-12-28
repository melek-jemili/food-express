# FoodExpress

Food ordering and delivery platform built on a Cloud Native microservices architecture, following the FoodExpress technical specification v1.0.

## Stack

| Layer | Technology |
|---|---|
| Frontend | React (Vite), JWT stored in sessionStorage |
| Gateway | Spring Cloud Gateway (port 8080) |
| Auth | Simple JWT (HS256): issued by user-service, validated by gateway and every service |
| Services | Java 21, Spring Boot 3.3, Spring Security (JWT resource server), Spring Data JPA |
| Communication | Dapr 1.14 (Pub/Sub + Service Invocation) over RabbitMQ 3.13 |
| Database | PostgreSQL 16, one logical database per service |
| Packaging | Docker, Docker Compose, GitHub Actions |

## Services

| Service | Port | Database | Role |
|---|---|---|---|
| api-gateway | 8080 (public) | none | Single entry point, JWT check, CORS, routing |
| user-service | 8081 | foodexpress_users | Accounts, profiles, addresses, login/register, JWT issuing |
| restaurant-service | 8082 | foodexpress_restaurants | Restaurants, categories, dishes |
| order-service | 8083 | foodexpress_orders | Order lifecycle, price snapshot, events |
| delivery-service | 8084 | foodexpress_deliveries | Delivery creation, assignment, completion |

Only the gateway (8080), the frontend (3000), RabbitMQ UI (15672) and PostgreSQL (5432, dev only) are published. Service ports stay internal.

## Event flow

```
Order Service --OrderCreated--> Restaurant Service (log)
Order Service --OrderAccepted--> (available to any consumer)
Order Service --OrderReady--> Delivery Service --creates delivery (AVAILABLE)
Delivery Service --DeliveryAssigned--> Order Service (READY -> DELIVERY_ASSIGNED)
Delivery Service --DeliveryCompleted--> Order Service (-> DELIVERED)
```

Common envelope: `eventId, eventType, eventVersion, occurredAt, aggregateId, payload`. Consumers are idempotent (`ProcessedEvent` table, plus a unique constraint on `orderId` for deliveries).

## Quick start

```
cp .env.example .env
docker compose up --build
```

Open http://localhost:3000. See `INSTRUCTIONS.md` for accounts, the end-to-end scenario, API examples and troubleshooting.

## Repository layout

```
frontend/  api-gateway/  user-service/  restaurant-service/
order-service/  delivery-service/
infrastructure/{dapr/components, postgres}
docker-compose.yml  .env.example  .github/workflows/ci.yml
```
