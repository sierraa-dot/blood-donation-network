# RéseauDon — Blood Donation Network

RéseauDon is a full-stack platform for blood donation and emergency coordination in Tunisia. It connects donors with hospitals, helps hospitals coordinate urgent blood requests, and notifies compatible donors when help is needed.

## Features

- **Donor and hospital accounts:** JWT authentication with role-based access and dedicated dashboards.
- **Donation eligibility:** A scheduled task automatically expires overdue requests. Donors become eligible again 56 days after a fulfilled donation.
- **Real-time alerts:** STOMP over WebSockets routes new request notifications to compatible, available donors.
- **Hospital coordination:** Summary cards powered by `GET /api/hospital/stats`, request and pledge management, and client-side status and urgency filters. Donors can filter requests by blood type, urgency, and location.
- **Interactive map:** Leaflet with OpenStreetMap tiles groups requests by Tunisian governorate. Marker color reflects the highest active urgency in that governorate.
- **Donation history and certificate:** `GET /api/donors/me/history` returns donation history. Donors can print an *Attestation de don* using `window.print()` and print-specific CSS.
- **API documentation and demo data:** Swagger UI documents the API and accepts JWTs through its authorization dialog. Idempotent demo data is seeded at startup.
- **Caching:** Redis caches active requests and evicts stale entries after relevant updates.

## Tech Stack

- **Backend:** Java 17, Spring Boot 3.4, Spring Security, Spring Data JPA
- **Frontend:** Angular 20, TypeScript, Tailwind CSS
- **Data:** PostgreSQL 16, Redis 7
- **Real time and maps:** STOMP/WebSockets, Leaflet, OpenStreetMap
- **Authentication and delivery:** JWT, Docker, Docker Compose, GitHub Actions CI

## Quick Start

Build and start the application and its dependencies:

```bash
docker compose up -d --build
```

- **Frontend:** <http://localhost:4200>
- **Backend API:** <http://localhost:8080>
- **Swagger UI:** <http://localhost:8080/swagger-ui.html>

## Demo Accounts

All seeded demo accounts use the password `TunisiaDemo2026!`.

| Role | Email |
| --- | --- |
| Hospital | `contact@farhat-hached.tn` |
| Hospital | `bloodbank@mongi-slim.tn` |
| Hospital | `contact@gafsa-hospital.tn` |
| Donor | `amina.benali@example.tn` |
| Donor | `youssef.trabelsi@example.tn` |
| Donor | `sara.mansour@example.tn` |

## Testing and CI

Run the full backend Maven test suite in a disposable Docker container (currently 18 passing tests):

```bash
docker run --rm \
  -v "$PWD/backend:/workspace" \
  -w /workspace \
  maven:3.9-eclipse-temurin-17 \
  mvn -B test
```

Build the Angular production bundle:

```bash
cd frontend
npm ci
npm run build
```

GitHub Actions runs `CacheConfigTest` for the backend and builds the Angular app on pushes and pull requests to `main`.

## Screenshots

- [Donor dashboard](docs/screenshots/donor-dashboard.png)
- [Hospital dashboard](docs/screenshots/hospital-dashboard.png)

Additional screenshots, such as the map view or printable donation certificate, can be added under `docs/screenshots/`.
