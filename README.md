# Blood Donation Network

A full-stack web application connecting blood donors with hospitals in Tunisia during urgent shortages. Donors can view compatible active requests and commit to donating, while hospitals manage requests and track pledge fulfillment in real time.

## Tech Stack

- **Backend:** Java, Spring Boot, Spring Security (JWT), Spring Data JPA
- **Frontend:** Angular, TypeScript, Tailwind CSS
- **Database & Cache:** PostgreSQL, Redis
- **DevOps:** Docker & Docker Compose

## Key Features

- **Role-based authentication:** Separate dashboards and permissions for `DONOR` and `HOSPITAL` accounts via JWT.
- **Compatible blood request matching:** Donors automatically see active requests matching their blood type and status.
- **Full pledge lifecycle:** Donors can commit (`COMMITTED`) or withdraw (`WITHDRAWN`) a pledge; hospitals can mark pledges as `FULFILLED` or `CANCELLED`.
- **Smart UI state:** Displays `Engagé ✓` and `Annuler mon engagement` instead of allowing duplicate submissions (`409 Conflict`).
- **Redis caching:** Caches active requests and evicts stale entries automatically on pledge/request updates.

## Quick Start

Run the entire stack with a single command:

```bash
docker compose up -d --build
```

- **Frontend:** http://localhost:4200
- **Backend API:** http://localhost:8080

## Demo Accounts

| Role | Email | Password |
| :--- | :--- | :--- |
| Donor | `amina.benali@example.tn` | `TunisiaDemo2026!` |

*(Check your backend seed data for the hospital demo account credentials.)*

## Main API Endpoints

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `POST` | `/api/auth/login` | Authenticate and receive a JWT access token |
| `GET` | `/api/donors/me` | Get authenticated donor profile |
| `GET` | `/api/donors/me/requests` | List compatible active blood requests with pledge status |
| `POST` | `/api/requests/{id}/pledges` | Commit a donor pledge to a request |
| `DELETE` | `/api/requests/{id}/pledge` | Withdraw the authenticated donor's pledge |
| `GET` | `/api/hospital/requests` | List requests owned by the authenticated hospital |
| `PATCH` | `/api/hospital/requests/{requestId}/pledges/{pledgeId}` | Update pledge status (`FULFILLED` / `CANCELLED`) |

## Screenshots

- Donor Dashboard: `docs/screenshots/donor-dashboard.png`
- Hospital Dashboard: `docs/screenshots/hospital-dashboard.png`
