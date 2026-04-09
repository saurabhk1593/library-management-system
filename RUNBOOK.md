# Library Management System — Runbook

Operational reference for running, maintaining, and troubleshooting the Library Management API.

---

## Table of Contents

1. [System Overview](#1-system-overview)
2. [Prerequisites](#2-prerequisites)
3. [Environment Variables](#3-environment-variables)
4. [Running the Application](#4-running-the-application)
   - [Option A — Docker Compose (recommended)](#option-a--docker-compose-recommended)
   - [Option B — Local (Maven + external MySQL)](#option-b--local-maven--external-mysql)
5. [Verifying the Deployment](#5-verifying-the-deployment)
6. [API Quick Reference](#6-api-quick-reference)
7. [Database](#7-database)
8. [Seed Data](#8-seed-data)
9. [Notification System](#9-notification-system)
10. [Logs](#10-logs)
11. [Health & Metrics](#11-health--metrics)
12. [Stopping & Cleanup](#12-stopping--cleanup)
13. [Troubleshooting](#13-troubleshooting)

---

## 1. System Overview

| Item | Value |
|---|---|
| Language / Runtime | Java 21 (Virtual Threads enabled) |
| Framework | Spring Boot 3.3 |
| Database | MySQL 8.0 |
| Migrations | Flyway (auto-runs on startup) |
| Default port | `8080` |
| DB port | `3306` |

**Request flow:**

```
Client → BookController → BookService → BookRepository (MySQL)
                                     ↘ NotificationService (@Async) → NotificationLogRepository
                                                                     → NotificationChannel (log / email / Kafka)
```

---

## 2. Prerequisites

| Tool | Minimum version | Check |
|---|---|---|
| Docker | 24+ | `docker --version` |
| Docker Compose | 2.20+ | `docker compose version` |
| Java (local runs only) | 21 | `java -version` |
| Maven (local runs only) | 3.9+ | `mvn -version` |

---

## 3. Environment Variables

The application reads these at startup. Docker Compose sets them automatically; override as needed.

| Variable | Default | Description |
|---|---|---|
| `DB_USER` | `root` | MySQL username |
| `DB_PASSWORD` | `root` | MySQL password |
| `SPRING_DATASOURCE_URL` | see `application.yml` | Full JDBC URL (overridden in Compose) |
| `SERVER_PORT` | `8080` | HTTP port |

---

## 4. Running the Application

### Option A — Docker Compose (recommended)

Starts the app and MySQL together. Flyway migrations run automatically.

**Build and start:**
```bash
docker compose up --build
```

**Start without rebuilding (after first run):**
```bash
docker compose up
```

**Start in the background:**
```bash
docker compose up -d --build
```

**Expected startup output:**
```
library-mysql  | ready for connections
library-app    | Started LibraryApplication in X.XXX seconds
library-app    | Successfully applied 2 migrations to schema "library_db"
```

---

### Option B — Local (Maven + external MySQL)

**Step 1 — Start MySQL:**
```bash
docker run -d \
  --name library-mysql \
  -e MYSQL_ROOT_PASSWORD=root \
  -e MYSQL_DATABASE=library_db \
  -p 3306:3306 \
  mysql:8.0
```

**Step 2 — Run the application:**
```bash
./mvnw spring-boot:run
```

Or with explicit credentials:
```bash
DB_USER=root DB_PASSWORD=root ./mvnw spring-boot:run
```

**Step 3 — Run tests (no MySQL needed — uses H2 in-memory):**
```bash
./mvnw test
```

---

## 5. Verifying the Deployment

**Health check:**
```bash
curl http://localhost:8080/actuator/health
```
Expected response:
```json
{"status":"UP"}
```

**List books (seed data):**
```bash
curl http://localhost:8080/api/v1/books
```
Expected: 5 books from the seed data.

**Search books:**
```bash
curl "http://localhost:8080/api/v1/books/search?query=clean"
```

---

## 6. API Quick Reference

### Books — base path `/api/v1/books`

| Method | Path | Description | Success |
|---|---|---|---|
| `POST` | `/api/v1/books` | Create a book | 201 |
| `GET` | `/api/v1/books` | Paginated list (filters: `author`, `publishedYear`, `page`, `size`) | 200 |
| `GET` | `/api/v1/books/{id}` | Get book by id | 200 / 404 |
| `PATCH` | `/api/v1/books/{id}` | Partial update | 200 / 404 |
| `DELETE` | `/api/v1/books/{id}` | Soft delete | 204 / 404 |
| `GET` | `/api/v1/books/search?query=` | Full-text search (`page`, `size` supported) | 200 |

**Create book example:**
```bash
curl -X POST http://localhost:8080/api/v1/books \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Clean Code",
    "author": "Robert C. Martin",
    "isbn": "9780132350884",
    "publishedYear": 2008,
    "availabilityStatus": "AVAILABLE"
  }'
```

**Update availability (triggers notification if BORROWED → AVAILABLE):**
```bash
curl -X PATCH http://localhost:8080/api/v1/books/3 \
  -H "Content-Type: application/json" \
  -d '{"availabilityStatus": "AVAILABLE"}'
```

---

### Wishlist — base path `/api/v1/users/{userId}/wishlist`

| Method | Path | Description | Success |
|---|---|---|---|
| `POST` | `/api/v1/users/{userId}/wishlist/{bookId}` | Add book to wishlist | 201 / 404 / 409 |
| `DELETE` | `/api/v1/users/{userId}/wishlist/{bookId}` | Remove from wishlist | 204 / 404 |

**Add to wishlist:**
```bash
curl -X POST http://localhost:8080/api/v1/users/1/wishlist/3
```

---

### Common error responses

| HTTP | Scenario |
|---|---|
| 400 | Validation failure (field errors in `data`) or illegal argument (future year) |
| 404 | Book or user not found |
| 409 | Duplicate ISBN or duplicate wishlist entry |
| 500 | Unexpected server error |

---

## 7. Database

### Schema overview

| Table | Purpose |
|---|---|
| `users` | Library members |
| `books` | Book catalogue with soft-delete (`deleted`, `deleted_at`) |
| `wishlists` | User ↔ book interest, unique on `(user_id, book_id)` |
| `notification_logs` | Audit trail of all notifications (insert-only) |

### Key indexes

| Index | Table | Purpose |
|---|---|---|
| `ft_books_title_author` | `books` | FULLTEXT search on title + author |
| `idx_books_author_status_deleted` | `books` | Covering index for filtered list queries |
| `idx_wishlist_book_id` | `wishlists` | Fast fan-out: "who wishlisted this book?" |
| `idx_notif_status` | `notification_logs` | Status-based replay / retry queries |

### Migrations

Flyway runs migrations automatically on startup from `src/main/resources/db/migration/`.

| Version | File | Description |
|---|---|---|
| V1 | `V1__initial_schema.sql` | Creates all tables and indexes |
| V2 | `V2__seed_data.sql` | Inserts 3 users, 5 books, and 3 wishlist entries |

**Check migration status (connect to MySQL):**
```bash
docker exec -it library-mysql mysql -uroot -proot library_db \
  -e "SELECT version, description, installed_on, success FROM flyway_schema_history;"
```

### Connect to MySQL directly

```bash
docker exec -it library-mysql mysql -uroot -proot library_db
```

**Useful queries:**
```sql
-- All non-deleted books
SELECT id, title, availability_status FROM books WHERE deleted = 0;

-- All wishlist entries with user and book names
SELECT u.username, b.title FROM wishlists w
JOIN users u ON u.id = w.user_id
JOIN books b ON b.id = w.book_id;

-- Recent notification logs
SELECT id, user_id, book_id, status, created_at FROM notification_logs
ORDER BY created_at DESC LIMIT 20;

-- Pending notifications (for retry inspection)
SELECT * FROM notification_logs WHERE status = 'PENDING';
```

---

## 8. Seed Data

Loaded by `V2__seed_data.sql` on first startup.

**Users:**

| id | username | email |
|---|---|---|
| 1 | alice | alice@library.com |
| 2 | bob | bob@library.com |
| 3 | carol | carol@library.com |

**Books:**

| id | title | author | status |
|---|---|---|---|
| 1 | Clean Code | Robert C. Martin | AVAILABLE |
| 2 | The Pragmatic Programmer | David Thomas | AVAILABLE |
| 3 | Designing Data-Intensive Applications | Martin Kleppmann | BORROWED |
| 4 | Effective Java | Joshua Bloch | AVAILABLE |
| 5 | Java Concurrency in Practice | Brian Goetz | BORROWED |

**Wishlists:**
- Alice (1) and Bob (2) have wishlisted book 3 (DDIA)
- Carol (3) has wishlisted book 5 (Java Concurrency in Practice)

**To trigger a notification fan-out with seed data:**
```bash
# Mark DDIA as available — Alice and Bob will be notified
curl -X PATCH http://localhost:8080/api/v1/books/3 \
  -H "Content-Type: application/json" \
  -d '{"availabilityStatus": "AVAILABLE"}'
```
Watch the app logs for `[NOTIFICATION]` lines example below:    

library-app    | 2026-04-08T15:37:06.782Z  INFO 1 --- [library-management] [ notification-2] c.l.notification.NotificationService     : Starting wishlist notification fan-out: bookId=31 title='Design Patterns: Elements of Reusable Object-Oriented Software - 2' .


---

## 9. Notification System

Notifications fire asynchronously when a book transitions from `BORROWED` → `AVAILABLE`.

**Flow:**
1. `BookService.updateBook()` detects the status transition and calls `notificationService.notifyWishlistedUsers()`.
2. The call returns immediately (fire-and-forget); the HTTP response is not delayed.
3. On the `notificationExecutor` thread pool, the service:
   - Queries all wishlisters for the book.
   - Inserts `notification_logs` rows in a single batched INSERT (`status = PENDING`).
   - Calls `NotificationChannel.dispatch()` for each user (currently logs to SLF4J).
4. The notification runs in its own transaction (`REQUIRES_NEW`), so a notification failure does **not** roll back the book status update.

**Thread pool settings** (configurable in `application.yml`):

| Property | Default | Description |
|---|---|---|
| `notification.worker.core-pool-size` | 4 | Minimum threads kept alive |
| `notification.worker.max-pool-size` | 20 | Maximum threads under burst |
| `notification.worker.queue-capacity` | 10000 | Tasks queued before rejection |

**To swap the notification channel** (e.g., to email), implement `NotificationChannel` and mark it `@Primary`. No other code changes needed.

---

## 10. Logs

### Docker Compose

```bash
# Follow all logs
docker compose logs -f

# App only
docker compose logs -f app

# MySQL only
docker compose logs -f mysql
```

### Log levels

| Logger | Level | Purpose |
|---|---|---|
| `com.library` | INFO | Application business events |
| `org.springframework.orm.jpa` | WARN | Suppress routine JPA noise |

**Key log patterns to watch:**

| Pattern | Meaning |
|---|---|
| `Book created: id=X isbn=Y` | Successful book creation |
| `Book updated: id=X status=Y` | Book status change |
| `Book soft-deleted: id=X` | Soft delete executed |
| `Starting wishlist notification fan-out: bookId=X` | Async notification started |
| `Notification fan-out complete: bookId=X notified=N` | Fan-out finished for N users |
| `[NOTIFICATION] userId=X email=Y` | Individual notification dispatched |
| `Notification task rejected — queue full` | Executor queue saturated; scale up pool or add broker |

---

## 11. Health & Metrics

Spring Boot Actuator is enabled at `/actuator`.

| Endpoint | URL | Description |
|---|---|---|
| Health | `GET /actuator/health` | Overall UP/DOWN status |
| Info | `GET /actuator/info` | Application metadata |
| Metrics | `GET /actuator/metrics` | Available metric names |

**Example metric queries:**
```bash
# JVM memory
curl http://localhost:8080/actuator/metrics/jvm.memory.used

# HTTP request count
curl http://localhost:8080/actuator/metrics/http.server.requests

# HikariCP active connections
curl http://localhost:8080/actuator/metrics/hikaricp.connections.active
```

---

## 12. Stopping & Cleanup

**Stop containers (keep database volume):**
```bash
docker compose down
```

**Stop and delete all data (wipes MySQL volume):**
```bash
docker compose down -v
```

**Remove built images:**
```bash
docker compose down --rmi local
```

**Full reset (stop, delete data, remove images):**
```bash
docker compose down -v --rmi local
```

---

## 13. Troubleshooting

### App fails to start — "Communications link failure"

The app started before MySQL was ready. Docker Compose's `healthcheck` + `depends_on: condition: service_healthy` normally prevents this, but if it occurs:

```bash
docker compose down
docker compose up
```

If it persists, increase `start_period` in the MySQL healthcheck in `docker-compose.yml`.

---

### App fails to start — "Table 'library_db.flyway_schema_history' doesn't exist" / migration error

Flyway failed on a previous run, leaving the schema in a partial state. Reset the database:

```bash
docker compose down -v   # wipes the MySQL volume
docker compose up --build
```

---

### Port 8080 or 3306 already in use

Find and stop the conflicting process:

```bash
# Find what is using port 8080
lsof -i :8080

# Find what is using port 3306
lsof -i :3306
```

Or change the host ports in `docker-compose.yml`:
```yaml
ports:
  - "8081:8080"   # app on 8081
  - "3307:3306"   # mysql on 3307
```

---

### No notification logs appearing after PATCH

1. Check the book was actually `BORROWED` before the patch — the notification only fires on a `BORROWED → AVAILABLE` transition.
2. Check the app log for `Starting wishlist notification fan-out`. If absent, no users have wishlisted the book.
3. Check the `notification_logs` table:
   ```bash
   docker exec -it library-mysql mysql -uroot -proot library_db \
     -e "SELECT * FROM notification_logs ORDER BY created_at DESC LIMIT 10;"
   ```

---

### Queue-full rejection warning in logs

```
Notification task rejected — queue full. Consider scaling pool or adding a queue broker.
```

The `notificationExecutor` queue is saturated. Options:
- Increase `notification.worker.queue-capacity` in `application.yml`.
- Increase `max-pool-size`.
- Replace `LoggingNotificationChannel` with a Kafka producer to offload fan-out entirely.

---

### Rebuild only the app image (after code changes)

```bash
docker compose build app
docker compose up
```

---

### Reset seed data without full wipe

```bash
docker exec -it library-mysql mysql -uroot -proot library_db -e "
  DELETE FROM notification_logs;
  DELETE FROM wishlists;
  DELETE FROM books;
  DELETE FROM users;
  DELETE FROM flyway_schema_history WHERE version = '2';
"
# Then restart the app to re-run V2 migration
docker compose restart app
```