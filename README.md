# Library Management System

A production-grade Spring Boot API for managing a library's book inventory with asynchronous wishlist notifications.

---

## Architecture & Design Decisions

### Framework: Spring Boot 3.3 + Java 21 Virtual Threads
For 1M user-minutes throughput, the key bottleneck is thread-pool exhaustion under I/O wait. Java 21 Virtual Threads (enabled via `spring.threads.virtual.enabled=true`) let each HTTP request run on a cheap VT — the OS-level thread is released during DB I/O, so you get near-unlimited concurrency with a small platform-thread pool. No Reactor/WebFlux complexity needed.

### Database: MySQL 8 + HikariCP
- Pool size: 50 connections (each VT yields during DB wait, so 50 connections serve thousands of concurrent VTs)
- `rewriteBatchedStatements=true` — turns N single INSERTs into one wire round-trip
- Hibernate batch size = 50 for notification fan-out bulk inserts
- FULLTEXT index on `(title, author)` for search; covering indexes for filter queries

---

## Design Patterns Applied

| Pattern | Where | Why |
|---|---|---|
| **Builder** | `ApiResponse`, `PagedResponse`, all DTOs | Immutable, readable construction |
| **Facade** | `BookService` | Single entry point hiding repo + mapper + notification orchestration |
| **Strategy** | `NotificationChannel` interface | Swap logging → email → Kafka without touching service |
| **Observer (async)** | `NotificationService @Async` | Decouple book-return event from notification side-effect |
| **Mapper (Data Mapper)** | `BookMapper` (MapStruct) | Entity ↔ DTO decoupling; zero-reflection compile-time code |
| **Template Method** | `GlobalExceptionHandler` | All handlers follow the same response-building template |
| **Guard Clause** | Service layer | Early validation at top of methods; happy path stays flat |
| **Repository** | `BookRepository`, `WishlistRepository` | Data access abstraction with domain-specific query methods |

---

## Project Structure

```
src/main/java/com/library/
├── LibraryApplication.java            # Entry point + @EnableAsync
├── config/
│   ├── AsyncConfig.java               # notificationExecutor pool + VT executor
│   └── JpaConfig.java                 # @EnableJpaAuditing
├── common/
│   ├── audit/Auditable.java           # createdAt / updatedAt via Spring Data JPA
│   ├── exception/                     # ResourceNotFoundException, DuplicateResourceException
│   │   └── GlobalExceptionHandler.java
│   └── response/
│       ├── ApiResponse.java           # Uniform envelope {success, status, data, timestamp}
│       └── PagedResponse.java         # Pagination metadata wrapper
├── book/
│   ├── Book.java                      # Aggregate root; @SQLRestriction soft-delete filter
│   ├── AvailabilityStatus.java        # AVAILABLE | BORROWED
│   ├── BookDtos.java                  # CreateBookRequest, UpdateBookRequest, BookResponse
│   ├── BookMapper.java                # MapStruct mapper (compile-time, zero reflection)
│   ├── BookRepository.java            # JPA + custom JPQL queries
│   ├── BookService.java               # CRUD + notification trigger logic
│   └── BookController.java            # REST endpoints
├── user/
│   ├── User.java
│   └── UserRepository.java
├── wishlist/
│   ├── Wishlist.java                  # Join entity (user ↔ book)
│   ├── WishlistProjection.java        # Lightweight query projection
│   ├── WishlistRepository.java        # Fan-out query: "who wishlisted this book?"
│   ├── WishlistService.java
│   └── WishlistController.java
└── notification/
    ├── NotificationLog.java           # Audit trail of every notification prepared
    ├── NotificationStatus.java        # PENDING | SENT | FAILED
    ├── NotificationLogRepository.java
    ├── NotificationChannel.java       # Strategy interface
    ├── LoggingNotificationChannel.java # Default: logs via SLF4J
    └── NotificationService.java       # @Async fan-out with batch DB insert

src/main/resources/
├── application.yml
└── db/migration/
    ├── V1__initial_schema.sql         # Tables + indexes (FULLTEXT, covering, FK)
    └── V2__seed_data.sql              # Dev/test seed data

src/test/java/com/library/
├── book/
│   ├── BookTest.java                  # Domain model unit tests
│   ├── BookServiceTest.java           # Service unit tests (Mockito)
│   ├── BookControllerTest.java        # @WebMvcTest slice tests
│   └── BookRepositoryTest.java        # @DataJpaTest slice tests (H2 + Flyway)
├── wishlist/WishlistServiceTest.java
├── notification/NotificationServiceTest.java
└── integration/LibraryIntegrationTest.java  # Full stack (H2 + Awaitility for async)
```

---

## API Reference

### Books

| Method | Path | Description | Status |
|--------|------|-------------|--------|
| `POST` | `/api/v1/books` | Create a book | 201 |
| `GET` | `/api/v1/books?author=&publishedYear=&page=0&size=20` | Paginated list with filters | 200 |
| `GET` | `/api/v1/books/{id}` | Get book by ID | 200/404 |
| `PATCH` | `/api/v1/books/{id}` | Partial update (including status) | 200 |
| `DELETE` | `/api/v1/books/{id}` | Soft delete | 204 |
| `GET` | `/api/v1/books/search?query=clean&page=0&size=20` | Search by title or author | 200 |

### Wishlist

| Method | Path | Description | Status |
|--------|------|-------------|--------|
| `POST` | `/api/v1/users/{userId}/wishlist/{bookId}` | Add book to wishlist | 201 |
| `DELETE` | `/api/v1/users/{userId}/wishlist/{bookId}` | Remove from wishlist | 204 |

---

## Async Notification Flow

```
PATCH /api/v1/books/3  { availabilityStatus: "AVAILABLE" }
  │
  ├─▶ BookService.updateBook()
  │     ├── detect BORROWED → AVAILABLE transition
  │     ├── save book (TX commit)
  │     └── notificationService.notifyWishlistedUsers(bookId, title)   ← fire and forget
  │
  └─▶ HTTP 200 returned immediately ──────────────────────────────────▶ client
  
  [notificationExecutor thread pool]
  NotificationService.notifyWishlistedUsers()  (@Async + REQUIRES_NEW TX)
    ├── SELECT user_ids + emails WHERE wishlist.book_id = ?   ← idx_wishlist_book_id
    ├── saveAll(notificationLogs)                             ← single batched INSERT
    └── for each user: notificationChannel.dispatch()        ← pluggable Strategy
```

Key property: the API response is **never delayed** by notification processing. A failure in the notification TX does **not** roll back the book status update (`Propagation.REQUIRES_NEW`).

---

## Database Schema

### Indexes for performance at scale

```sql
-- books: fast author/year filter + soft-delete exclusion
INDEX idx_books_author_status_deleted (author, availability_status, deleted)

-- books: full-text search (MySQL FULLTEXT; falls back to LIKE in tests)
FULLTEXT INDEX ft_books_title_author (title, author)

-- wishlists: notification fan-out — "who wishlisted this book?"
INDEX idx_wishlist_book_id (book_id)

-- notification_logs: replay queries by status
INDEX idx_notif_status (status)
```

### Soft Delete
`deleted TINYINT(1)` + `deleted_at DATETIME(6)` on the `books` table.
Hibernate's `@SQLRestriction("deleted = 0")` transparently appends `AND deleted = 0` to every query — no manual filtering needed in application code. Hard-delete rows are still present for audit.

---

## Running the Application

### Prerequisites
- Java 21+
- MySQL 8+ (or Docker)
- Maven 3.9+

### Start MySQL with Docker
```bash
docker run -d \
  --name library-mysql \
  -e MYSQL_ROOT_PASSWORD=root \
  -e MYSQL_DATABASE=library_db \
  -p 3306:3306 \
  mysql:8
```

### Run
```bash
./mvnw spring-boot:run
```
Flyway will run V1 + V2 migrations automatically on startup.

### Run Tests (H2 in-memory — no MySQL needed)
```bash
./mvnw test
```

---

## Extending the Notification Channel

To add real email delivery, implement `NotificationChannel` and mark it `@Primary`:

```java
@Primary
@Component
@Profile("email")
public class EmailNotificationChannel implements NotificationChannel {
    private final JavaMailSender mailSender;
    
    @Override
    public void dispatch(Long userId, String email, String message) {
        // send email
    }
}
```

No changes to `NotificationService` or any other class. Open/Closed Principle.

To scale fan-out for millions of wishlisters, replace `LoggingNotificationChannel` with a `KafkaNotificationChannel` that publishes one event per user to a `library.notifications` topic. Consumers handle actual delivery with retry/DLQ.

---

## Throughput Notes for 1M User-Minutes

| Component | Choice | Reasoning |
|---|---|---|
| Threading | Virtual Threads (Java 21) | No pool exhaustion; OS thread released during DB I/O |
| Connection pool | HikariCP 50 connections | VTs yield; 50 connections serve thousands of VTs |
| Async executor | Dedicated `notificationExecutor` (4–20 threads, 10K queue) | Isolates fan-out burst from request handling |
| Batch writes | `hibernate.jdbc.batch_size=50` | Notification logs inserted in one wire round-trip |
| Search | LIKE-based (test), FULLTEXT (MySQL prod) | Sub-10ms for title/author search with index |
| Pagination | Keyset or offset (Spring Data Page) | Prevents unbounded result sets |
