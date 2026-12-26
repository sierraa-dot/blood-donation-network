# Réseau de Don de Sang & Urgences Médicales

A Tunisia-focused MVP for publishing urgent blood requests and matching them with available donors by blood compatibility and governorate.

## Current Components

- `backend/`: Java 17, Spring Boot 3, Spring Security with JWT, Spring Data JPA, PostgreSQL, Redis caching, and STOMP/WebSocket notifications.
- `frontend/`: Angular 20 standalone application with Tailwind CSS, donor and hospital dashboards, and STOMP alerts.
- `docker-compose.yml`: PostgreSQL, Redis, backend, and Nginx-served frontend services.

## Run with Docker Compose

1. Copy `.env.example` to `.env` and replace `JWT_SECRET` with a random value of at least 32 bytes.
2. From the repository root, run:

   ```sh
   docker compose up --build
   ```

The frontend is available at `http://localhost:4200`; the API listens on `http://localhost:8080`. PostgreSQL and Redis expose ports `5432` and `6379`. The frontend's Nginx server proxies `/api` and `/ws` to the backend. The backend initializes the schema and sample data on first launch. Set `SEED_DATA=false` to disable seed accounts.

For frontend-only development, run `npm start` from `frontend/`; Angular proxies API and WebSocket traffic to `http://localhost:8080`. Run `npm run build` in the same directory to create the production bundle.

Demo accounts share password `TunisiaDemo2026!`:

- Donor: `amina.benali@example.tn` (O-, Sousse, available)
- Donor: `youssef.trabelsi@example.tn` (A+, Monastir, available)
- Hospital: `contact@farhat-hached.tn`
- Hospital: `bloodbank@mongi-slim.tn`

Seed data is for local development only. Do not use demo credentials or development secrets in production.

## Backend Layout

```text
backend/src/main/java/tn/bdn/
├── config/       # Redis cache, seed data, STOMP configuration
├── controller/   # REST endpoints
├── dto/          # Validated request and response records
├── entity/       # JPA entities and enums
├── exception/    # JSON error responses and domain exceptions
├── repository/   # Spring Data JPA access
├── security/     # JWT REST filter, security rules, STOMP authentication
└── service/      # Business rules and workflows
```

## Main REST API

Authentication:

- `POST /api/auth/register/donor`
- `POST /api/auth/register/hospital`
- `POST /api/auth/login`
- `GET /api/auth/me` (JWT required)

Donor, bearer token required:

- `GET /api/donors/me`
- `PATCH /api/donors/me/availability` with `{ "available": true }`
- `GET /api/donors/me/requests`
- `POST /api/requests/{requestId}/pledges`
- `DELETE /api/requests/{requestId}/pledges/me` to withdraw a committed pledge

Donor-matching responses include `alreadyPledged` and `myPledgeStatus`, so the donor dashboard can show the current commitment state without relying on local-only state.

Requests:

- `GET /api/requests`
- `GET /api/requests/{requestId}`

Hospital, bearer token required:

- `POST /api/hospital/requests`
- `GET /api/hospital/requests`
- `GET /api/hospital/requests/{requestId}/pledges`
- `PATCH /api/hospital/requests/{requestId}/pledges/{pledgeId}/status` with `FULFILLED`, `CANCELLED`, or `NO_SHOW`
- `PATCH /api/hospital/requests/{requestId}/status` with `FULFILLED` or `CANCELLED`

STOMP connects at `/ws`; authenticated donors subscribe to `/user/queue/alerts`. The backend sends targeted notifications for URGENT and CRITICAL requests when blood compatibility and governorate match.

The donor dashboard shows compatible requests in the donor's governorate, supports availability and pledge actions, and displays live matching alerts. Donors can withdraw a committed pledge before donation. Availability reactivation is blocked until three months after the last donation. Hospitals can confirm a donation, cancel a commitment, or record a no-show. Confirmed donations update the donor's last donation date and availability; a request is automatically fulfilled when confirmed donations reach its required bag count. Pledge states are `COMMITTED`, `WITHDRAWN`, `FULFILLED`, `CANCELLED`, and `NO_SHOW`.

Blood types are represented as `A_POSITIVE`, `A_NEGATIVE`, `B_POSITIVE`, `B_NEGATIVE`, `AB_POSITIVE`, `AB_NEGATIVE`, `O_POSITIVE`, and `O_NEGATIVE`. Governorates use enum values such as `SOUSSE`, `MAHDIA`, `MONASTIR`, `TUNIS`, and `GAFSA`.
