<div align="center">

# 🗓️ Room Booking

**REST service for booking meeting rooms**

Rooms, bookings, overlap checks that prevent double booking, and free slot search.

![Java](https://img.shields.io/badge/Java-21+-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.5-6DB33F?logo=springboot&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-17-4169E1?logo=postgresql&logoColor=white)
![Hibernate](https://img.shields.io/badge/Hibernate-JPA-59666C?logo=hibernate&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?logo=docker&logoColor=white)

</div>

---

## 📖 About

The service helps book meeting rooms in an office, coworking space or library. An administrator sets up rooms, employees book them for the time they need, and the system makes sure a room cannot be taken by two bookings at once, even when requests arrive concurrently.

**Features**

- ✅ Room management: create, view, update, delete, disable for booking
- 🗓️ Booking for an arbitrary time period and cancelling a booking
- 🔒 Double booking protection: the room is locked at the database level
- 🕒 Free slots of a room for a chosen day
- 🔎 Booking search by room, owner, status and period, with pagination and sorting
- ⏱️ A scheduler that automatically completes past bookings
- 🔐 JWT authentication with `USER` and `ADMIN` roles
- 🛡️ Data validation and a uniform RFC 9457 error format (`ProblemDetail`)
- 🐳 One-command start with Docker Compose

## 🧰 Tech stack

| Layer | Technology |
|---|---|
| Language | Java 21+ |
| Framework | Spring Boot 3.5 (Web, Data JPA, Validation, Scheduling, OAuth2 Resource Server) |
| ORM | Hibernate / JPA, Spring Data JPA Specifications |
| Database | PostgreSQL 17 |
| Build | Maven |
| Containers | Docker, Docker Compose (multi-stage `Dockerfile`) |
| Utilities | Lombok |

## 🏗️ Architecture

<div align="center">
  <img src="docs/architecture.svg" alt="Architecture diagram: client, controllers, services, repositories, PostgreSQL, error handler and scheduler" width="900">
</div>

- **web**: controllers accept requests and validate data (`@Valid`), `ApiExceptionHandler` turns exceptions into responses.
- **security**: access rules, JWT setup and the login attempt limit.
- **service**: business rules and transaction boundaries; the booking completion scheduler lives here too.
- **repository**: Spring Data JPA, overlap queries and room locking.
- **dto**: request and response objects; database entities are not exposed.
- **domain**: the `Room`, `Booking` and `AppUser` entities, statuses and roles.

### Data model

**`users`**

| Column | Type | Description |
|---|---|---|
| `id` | bigint | Primary key |
| `email` | varchar | Email, unique |
| `password_hash` | varchar | BCrypt hash of the password |
| `role` | varchar | `USER`, `ADMIN` |

**`rooms`**

| Column | Type | Description |
|---|---|---|
| `id` | bigint | Primary key |
| `name` | varchar | Name, unique |
| `capacity` | int | Capacity, in people |
| `location` | varchar | Location |
| `active` | boolean | Whether the room can be booked |

**`bookings`**

| Column | Type | Description |
|---|---|---|
| `id` | bigint | Primary key |
| `room_id` | bigint | Reference to the room |
| `owner_email` | varchar | Owner's email |
| `start_time`, `end_time` | timestamptz | Booking period |
| `status` | varchar | `CONFIRMED`, `CANCELLED`, `COMPLETED` |
| `version` | bigint | Version for optimistic locking |

`bookings` has a composite index on `(room_id, start_time, end_time)`, which speeds up the overlap search.

### Project structure

```
.
├── docs/architecture.svg
├── SECURITY.md
└── room-booking
    ├── .env.example
    ├── Dockerfile
    ├── docker-compose.yml
    ├── pom.xml
    └── src
        ├── main
        │   ├── java/ru/itmo/booking
        │   │   ├── BookingApplication.java
        │   │   ├── domain/        Room, Booking, BookingStatus, AppUser, Role
        │   │   ├── dto/           requests, responses, BookingFilter, TimeSlot
        │   │   ├── repository/    RoomRepository, BookingRepository, UserRepository
        │   │   ├── security/      SecurityConfig, LoginThrottle
        │   │   ├── service/       RoomService, BookingService, AuthService
        │   │   └── web/           RoomController, BookingController, AuthController, ApiExceptionHandler
        │   └── resources/application.yml
        └── test/                  SecurityIT
```

## ✅ Requirements

- **Docker** with Docker Compose to run in containers
- To run the application outside Docker: **JDK 21+**, **Maven 3.9+** (or IntelliJ IDEA) and PostgreSQL 14+

## 🚀 Quick start

All commands in this section are run from the `room-booking/` subdirectory. First create the settings file and set your own values:

```bash
cd room-booking
cp .env.example .env
```

| Variable | Purpose |
|---|---|
| `DB_PASSWORD` | Database password (required) |
| `APP_JWT_SECRET` | Token signing key, at least 32 bytes (required); generate with `openssl rand -base64 48` |
| `APP_ADMIN_EMAIL`, `APP_ADMIN_PASSWORD` | The first administrator, created at startup if no user with this email exists; the password needs at least 10 characters |

Then choose one of the options.

### Option A. Everything in Docker

Start Docker Desktop, wait until it has fully loaded and run:

```bash
docker compose up --build
```

Compose builds the application image, starts PostgreSQL and waits until it is ready. The service is available at **http://localhost:8080**, the database on port **5433** (to avoid a conflict with a local PostgreSQL on 5432).

Stop: `docker compose down`. Stop and delete the data: `docker compose down -v`.

### Option B. Database in Docker, application from Maven or an IDE

```bash
docker compose up -d db
set -a; source .env; set +a   # Maven does not read .env by itself
mvn spring-boot:run
```

Or run `BookingApplication` in IntelliJ IDEA with the ▶ button next to `main`, after adding the variables from `.env` to the run configuration. The default settings already point to `localhost:5433`.

### Option C. Local PostgreSQL without Docker

```bash
set -a; source .env; set +a
psql postgres -c "CREATE ROLE booking LOGIN PASSWORD '$DB_PASSWORD';"
psql postgres -c "CREATE DATABASE booking OWNER booking;"

SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/booking mvn spring-boot:run
```

## 🔐 Authentication

All requests except registration and login require the `Authorization: Bearer <token>` header. A token is valid for 30 minutes. Only `ADMIN` can create, update and delete rooms. A regular user sees and cancels only their own bookings; an administrator has access to all of them.

| Method | Path | Description | Response |
|---|---|---|---|
| `POST` | `/api/auth/register` | Register a `USER` account | `201` |
| `POST` | `/api/auth/login` | Get a token | `200` |

Both take `email` and `password` (10 to 72 characters). After 5 failed logins within 15 minutes, login is blocked for that email + IP pair (`429`).

See [SECURITY.md](SECURITY.md) for the threat model.

### Check

Register, log in and request the room list (run from `room-booking/`):

```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email": "anna@example.com", "password": "long-password-1"}'

TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email": "anna@example.com", "password": "long-password-1"}' \
  | sed -E 's/.*"token":"([^"]+)".*/\1/')

curl http://localhost:8080/api/rooms -H "Authorization: Bearer $TOKEN"
```

On a fresh database the response is an empty page of rooms.

## ⚙️ Configuration

Settings are in `src/main/resources/application.yml`:

| Property | Default value |
|---|---|
| `spring.datasource.url` | `jdbc:postgresql://localhost:5433/booking` |
| `spring.datasource.username` | `booking` |
| `spring.datasource.password` | from `DB_PASSWORD`, no default |
| `spring.jpa.hibernate.ddl-auto` | `update` |
| `app.jwt.secret` | from `APP_JWT_SECRET`, no default |
| `app.admin.email`, `app.admin.password` | from `APP_ADMIN_EMAIL`, `APP_ADMIN_PASSWORD`, empty by default |
| `server.port` | `8080` (Spring Boot default) |

Any property can be overridden with an environment variable:

```bash
SERVER_PORT=9090 mvn spring-boot:run
```

## 📡 API

Times are passed in **ISO-8601 in UTC**, for example `2030-05-20T10:00:00Z`. A booking must start in the future.

### Rooms: `/api/rooms`

| Method | Path | Description | Access | Response |
|---|---|---|---|---|
| `GET` | `/api/rooms?minCapacity=&page=&size=&sort=` | List rooms | any user | `200` |
| `GET` | `/api/rooms/{id}` | Room by id | any user | `200` |
| `GET` | `/api/rooms/{id}/availability?date=yyyy-MM-dd` | Free slots for a day (UTC) | any user | `200` |
| `POST` | `/api/rooms` | Create a room | `ADMIN` | `201` |
| `PUT` | `/api/rooms/{id}` | Fully update a room | `ADMIN` | `200` |
| `DELETE` | `/api/rooms/{id}` | Delete a room (without bookings) | `ADMIN` | `204` |

Room fields:

| Field | Required | Rules |
|---|:---:|---|
| `name` | ✅ | Not blank, unique |
| `capacity` | ✅ | Greater than 0 |
| `location` | | Any string |
| `active` | | `true` by default; an inactive room cannot be booked |

### Bookings: `/api/bookings`

| Method | Path | Description | Response |
|---|---|---|---|
| `GET` | `/api/bookings` | Search bookings with filters | `200` |
| `GET` | `/api/bookings/{id}` | Booking by id | `200` |
| `POST` | `/api/bookings` | Create a booking | `201` |
| `PATCH` | `/api/bookings/{id}/cancel` | Cancel a booking | `200` |

Fields for creating a booking (the owner is taken from the token):

| Field | Required | Rules |
|---|:---:|---|
| `roomId` | ✅ | An existing room |
| `startTime` | ✅ | Strictly in the future |
| `endTime` | ✅ | After `startTime` |

Search parameters of `GET /api/bookings`, all optional:

| Parameter | Behavior | Example |
|---|---|---|
| `roomId` | Bookings of a specific room | `roomId=1` |
| `ownerEmail` | Exact email, case-insensitive; `ADMIN` only, a regular user always gets their own bookings | `ownerEmail=anna@example.com` |
| `status` | `CONFIRMED`, `CANCELLED` or `COMPLETED` | `status=CONFIRMED` |
| `from` | Bookings starting no earlier than this moment | `from=2030-05-20T00:00:00Z` |
| `to` | Bookings starting no later than this moment | `to=2030-05-21T00:00:00Z` |
| `page`, `size` | Page (zero-based) and its size | `page=0&size=10` |
| `sort` | Field and direction | `sort=startTime,desc` |

Fields available for `sort`: `id`, `ownerEmail`, `startTime`, `endTime`, `status`.

### Example scenario

This continues the [check](#check) above: `$TOKEN` is the user's token.

**1. Create a room** (as the administrator)

```bash
set -a; source .env; set +a

ADMIN_TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d "{\"email\": \"$APP_ADMIN_EMAIL\", \"password\": \"$APP_ADMIN_PASSWORD\"}" \
  | sed -E 's/.*"token":"([^"]+)".*/\1/')

curl -X POST http://localhost:8080/api/rooms \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"name": "Alpha", "capacity": 8, "location": "2nd floor"}'
```

```json
{ "id": 1, "name": "Alpha", "capacity": 8, "location": "2nd floor", "active": true }
```

**2. Book it**

```bash
curl -X POST http://localhost:8080/api/bookings \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "roomId": 1,
    "startTime": "2030-05-20T10:00:00Z",
    "endTime": "2030-05-20T11:00:00Z"
  }'
```

```json
{
  "id": 1,
  "roomId": 1,
  "roomName": "Alpha",
  "ownerEmail": "anna@example.com",
  "startTime": "2030-05-20T10:00:00Z",
  "endTime": "2030-05-20T11:00:00Z",
  "status": "CONFIRMED"
}
```

**3. See the free slots**

```bash
curl "http://localhost:8080/api/rooms/1/availability?date=2030-05-20" \
  -H "Authorization: Bearer $TOKEN"
```

```json
[
  { "from": "2030-05-20T00:00:00Z", "to": "2030-05-20T10:00:00Z" },
  { "from": "2030-05-20T11:00:00Z", "to": "2030-05-21T00:00:00Z" }
]
```

**4. Find bookings and cancel one**

```bash
curl "http://localhost:8080/api/bookings?roomId=1&status=CONFIRMED&sort=startTime,desc" \
  -H "Authorization: Bearer $TOKEN"
curl -X PATCH http://localhost:8080/api/bookings/1/cancel \
  -H "Authorization: Bearer $TOKEN"
```

## 📏 Business rules

| Rule | Result if violated |
|---|---|
| The booking starts in the future and ends after it starts | `400` with a list of fields |
| The room exists | `404` |
| The room is active | `409` |
| No overlap with another confirmed booking of the room | `409` "The room is already booked for the selected time" |
| Only a `CONFIRMED` booking that has not started yet can be cancelled | `409` |
| Bookings of adjacent intervals (11:00–12:00 right after 10:00–11:00) are allowed | `201` |
| Only a room without bookings can be deleted | `409` |
| A user accesses only their own bookings | `404` for someone else's booking |

Cancelled bookings do not block new ones: the room counts as free again.

## 🔒 How double booking is prevented

A booking is created in a single transaction:

1. The room row is locked with `SELECT ... FOR UPDATE` (`@Lock(PESSIMISTIC_WRITE)`).
2. Overlap with the room's confirmed bookings is checked.
3. The booking is saved, the transaction commits and the lock is released.

If two requests book the same room at the same time, the second waits for the first, then sees its booking and gets `409`. Bookings of different rooms do not block each other. Concurrent changes to one booking, such as a double cancellation, are protected by optimistic locking via the `@Version` field.

Periods `[A, B)` and `[C, D)` overlap when `C < B` and `D > A`.

## ⏱️ Scheduler

Once a minute `BookingService.completeFinished()` moves all `CONFIRMED` bookings that ended in the past to the `COMPLETED` status with a single `UPDATE`. The number of completed bookings is logged.

## ❗ Error format

Errors are returned as `application/problem+json`. Requests rejected for a missing or invalid token (`401`) or insufficient rights (`403`) are handled by Spring Security and do not use this format.

**`409`: the room is taken**
```json
{
  "type": "about:blank",
  "title": "Conflict",
  "status": 409,
  "detail": "The room is already booked for the selected time",
  "instance": "/api/bookings"
}
```

**`400`: validation error** (`errors` lists the invalid fields)
```json
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "Invalid request content.",
  "instance": "/api/bookings",
  "errors": { "startTime": "must be a future date", "periodValid": "End time must be after start time" }
}
```

**`404`: not found**
```json
{
  "type": "about:blank",
  "title": "Not Found",
  "status": 404,
  "detail": "Room with id=99 not found",
  "instance": "/api/rooms/99"
}
```

## 🗄️ Working with the database

Connect to the database in the container:

```bash
docker compose exec db psql -U booking -d booking
```

Useful queries:

```sql
\d bookings
SELECT id, room_id, start_time, end_time, status FROM bookings ORDER BY start_time;
```

## 🛠️ Troubleshooting

| Symptom | Cause and fix |
|---|---|
| `failed to connect to the docker API` | Docker is not running. Start Docker Desktop and repeat the command |
| `set DB_PASSWORD` or `set APP_JWT_SECRET` from Compose | There is no `.env` file or the variable is empty. See [Quick start](#-quick-start) |
| `Connection refused` on port 5433 | The database is not up. Run `docker compose up -d db` |
| `FATAL: role "booking" does not exist` | The application connected to a different PostgreSQL. Check the port in the URL: `lsof -i :5433`, or create the role and database (option C) |
| `port is already allocated` | Port 5433 or 8080 is taken. Change the port mapping in `docker-compose.yml` or stop the other process |
| `401` on a request | No token, or it has expired. Log in again |
| `403` when changing rooms | The `ADMIN` role is required |
| `400` and `JSON parse error` | Wrong time format. Use ISO-8601 with `Z`: `2030-05-20T10:00:00Z` |
| `400` with `startTime` in `errors` | The booking starts in the past. Specify a future time |
| `Port 8080 was already in use` | Run with `SERVER_PORT=9090` or stop the other process |
| `release version 5 not supported` in IntelliJ | The project has not been imported yet. Wait for indexing and click *Reload All Maven Projects* |
| Red code in the IDE while the application works | Enable Lombok annotation processing: *Settings → Compiler → Annotation Processors → Enable annotation processing* and check the Lombok plugin |
| Lombok error on a new JDK (`TypeTag :: UNKNOWN`) | Add `<lombok.version>1.18.42</lombok.version>` to `<properties>` in `pom.xml` |

## 🧭 Roadmap

- [ ] Concurrency test: 10 threads book the same time, exactly one booking succeeds (Testcontainers)
- [ ] Schema migrations with Flyway instead of `ddl-auto: update`
- [ ] A PostgreSQL `EXCLUDE USING gist` constraint as a second line of defense against overlaps
- [ ] Time zones and room working hours
- [ ] API documentation with Swagger / OpenAPI

> ℹ️ In the current version the schema is created automatically (`ddl-auto: update`). This is convenient for development, but in production it should be replaced with managed migrations.
