# member-documents-api

[![CI](https://github.com/baaaaaadr/member-documents-api/actions/workflows/ci.yml/badge.svg)](https://github.com/baaaaaadr/member-documents-api/actions/workflows/ci.yml)

A Spring Boot 4 REST API that runs the paperwork of a membership association: yearly fees with numbered PDF receipts, event registration with QR-code tickets, check-in at the door and certificates of attendance.

*Version française : [README.fr.md](README.fr.md)*

The domain is not invented. It comes from a membership platform I built and run in production for a professional association (Next.js and Supabase). This repository re-implements its documents back end in Java, with the same rules and the same security requirements.

## What it does

| Who | Can |
|---|---|
| Administrator | create members, record a membership payment (the receipt number is assigned automatically), create events, check people in by scanning their QR code |
| Member | sign in, list their memberships and download each receipt (PDF), see upcoming events with the seats left, register, download their QR ticket, download their certificate of attendance once checked in |
| Anyone else | nothing: every endpoint except sign-in requires a valid token |

## Stack

- Java 21, Spring Boot 4.2 (Spring Framework 7, Spring Security 7, Hibernate 7)
- PostgreSQL 17, schema managed by Flyway; Hibernate only validates the mapping
- Stateless authentication: the API issues short-lived JWTs (HS256) and validates them as an OAuth2 resource server; roles travel in the token
- Apache PDFBox for the receipts and certificates, ZXing for the QR codes
- Tests: JUnit 5, MockMvc, AssertJ, Testcontainers (a real PostgreSQL in Docker), JaCoCo coverage
- GitHub Actions CI, multi-stage Dockerfile, Docker Compose for a local stack

## Design decisions worth reading

**Someone else's document looks like a missing one.** A member who asks for another member's receipt, ticket or certificate gets `404`, exactly like an id that does not exist, so ids cannot be probed. Anonymous calls get `401`, members calling admin endpoints get `403`. The full matrix is tested in [`AccessControlTests`](src/test/java/com/theswarmers/memberdocs/AccessControlTests.java).

**Receipt numbers have no gaps and no duplicates.** `R-2026-0001`, `R-2026-0002`... come from one counter row per year, incremented by an atomic `INSERT ... ON CONFLICT DO UPDATE ... RETURNING` inside the payment transaction ([`ReceiptNumbers`](src/main/java/com/theswarmers/memberdocs/membership/ReceiptNumbers.java)). Concurrent payments wait for each other, and a failed payment gives its number back.

**The last seat cannot be sold twice.** Registration locks the event row (`SELECT ... FOR UPDATE`) before counting seats. [`EventRegistrationTests`](src/test/java/com/theswarmers/memberdocs/EventRegistrationTests.java) fires 20 concurrent registrations at a 5-seat event and expects exactly 5 to succeed. Remove the lock and the same test fails: 10 seats were sold in our run.

**QR tickets carry a secret, not an id.** Each registration gets a random UUID (122 random bits) as its check-in code; the QR code contains only that. Scanning twice is harmless and reported as such.

**Sign-in does not reveal which emails exist.** Wrong password and unknown email return the same message, and both paths run a password hash comparison so they take the same time.

**Documents are generated, never stored.** Receipts and certificates are rendered on demand from the database, so a correction in the data is reflected the next time the document is opened.

## Architecture

```mermaid
flowchart LR
    client[Member app / admin scanner] -->|Bearer JWT| sec[Spring Security<br/>resource server]
    sec --> api[REST controllers]
    api --> svc[Services<br/>transactions, ownership checks]
    svc --> repo[Spring Data JPA]
    svc --> docs[PDFBox / ZXing<br/>receipts, certificates, QR]
    repo --> db[(PostgreSQL<br/>Flyway migrations)]
```

Code is organised by feature: `auth`, `member`, `membership`, `event`, `document`, plus `config` and `web` (error mapping to RFC 9457 problem details).

## Run it

Requirements: JDK 21 and Docker.

```bash
# Everything in one command: starts a throwaway PostgreSQL container and the API on :8080
./mvnw spring-boot:test-run
# demo administrator (exists only in that container): admin@demo.local / demo-admin-password
```

Then follow [`api.http`](api.http), a ten-step walkthrough (sign in, create a member, record a payment, create an event, register, get the ticket, check in, download the certificate) that runs in VS Code (REST Client) or IntelliJ.

Or with Docker Compose (PostgreSQL + API image):

```bash
docker compose up --build
```

## Test it

```bash
./mvnw verify
```

22 integration tests run against PostgreSQL 17 in Docker, through the real security filter chain. Coverage report: `target/site/jacoco/index.html` (about 93 % of lines).

## API

| Method | Path | Role |
|---|---|---|
| POST | `/api/auth/token` | public |
| GET | `/api/me`, `/api/me/memberships`, `/api/me/registrations` | member |
| GET | `/api/memberships/{id}/receipt.pdf` | owner or admin |
| GET | `/api/events` | member |
| POST | `/api/events/{id}/registrations` | member |
| GET | `/api/registrations/{id}/ticket.png` | owner or admin |
| GET | `/api/registrations/{id}/certificate.pdf` | owner or admin, after check-in |
| POST | `/api/admin/members`, `/api/admin/memberships`, `/api/admin/events`, `/api/admin/check-ins` | admin |

Errors use `application/problem+json` (`400` validation, `401`, `403`, `404`, `409` duplicates and full events).

## Configuration

| Variable | Purpose |
|---|---|
| `DATABASE_URL`, `DATABASE_USER`, `DATABASE_PASSWORD` | PostgreSQL connection |
| `APP_JWT_SECRET` | token signing secret, at least 32 bytes (a random one is generated when unset: local use only) |
| `APP_ADMIN_EMAIL`, `APP_ADMIN_PASSWORD` | first administrator, created at startup if missing |
| `APP_ORGANISATION_NAME`, `APP_ORGANISATION_CITY` | printed on the documents |

## Known limits

- The PDFs use the built-in Helvetica font: characters outside Western European sets are replaced by `?` (tested). A production deployment would embed a Unicode TrueType font.
- No refresh tokens or password reset flow: out of scope for this documents service.

## Author

Hassan El Allali, [The Swarmers](https://theswarmers.com). MIT licence.
