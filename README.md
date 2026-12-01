# URL Shortener — Backend

REST API that turns long URLs into 7-character short links, redirects visitors and counts clicks.
Built with Spring Boot 4 and Kotlin, backed by PostgreSQL.

Frontend: [url-shortener-frontend](https://github.com/IainMosima/url-shortener-frontend) (Vue 3).

```
POST /api/v1/urls  {"original_url": "https://github.com/ps5-linux/ps5-linux-loader"}
→ 201 {"short_code": "7lFvoD5", "short_url": "http://localhost:8080/7lFvoD5", ...}

GET /7lFvoD5  → 302 Location: https://github.com/ps5-linux/ps5-linux-loader
```

## Features
- Create, list, view, edit and delete short links
- `302` redirect from `/{code}`, with an atomic click counter
- Optional expiry: expired links return `410 Gone`
- Soft delete: deleted links disappear from the API but stay in the database
- Validation errors returned as RFC 9457 Problem Details, keyed by request field

## Stack
| | |
|---|---|
| Language | Kotlin 2.4, Java 21 |
| Framework | Spring Boot 4.2 (Web MVC, Data JPA, Validation) |
| Database | PostgreSQL 16 (Docker) |
| Migrations | Liquibase (YAML changelogs) |
| Tests | JUnit 5, in-memory fakes, Testcontainers |

## Quick start
Prerequisites: JDK 21+, Docker.

```bash
docker compose up -d       # Postgres on localhost:5432
./mvnw spring-boot:run     # API on http://localhost:8080
```

Liquibase creates the schema on startup. Then try it:

```bash
curl -X POST localhost:8080/api/v1/urls \
  -H 'Content-Type: application/json' \
  -d '{"original_url":"https://github.com/ps5-linux/ps5-linux-loader"}'

curl -i localhost:8080/<short_code>          # 302 to GitHub
curl localhost:8080/api/v1/urls              # all links, newest first
```

## Configuration
Every setting has a local default, so nothing needs to be set for development.

| Env var | Default | Purpose |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/shortener_db` | JDBC URL |
| `DB_USER` / `DB_PASSWORD` | `root` / `supersecret` | DB credentials (local dev only) |
| `BASE_URL` | `http://localhost:8080` | Prefix used to build `short_url` |
| `CORS_ORIGINS` | `http://localhost:5173` | Allowed frontend origins (comma separated) |

## API
Base path `/api/v1/urls`. All JSON is snake_case, and timestamps are ISO-8601 UTC.

| Method | Path | Body | Success | Errors |
|---|---|---|---|---|
| GET | `/api/v1/urls` | – | `200 UrlResponse[]` (newest first) | – |
| POST | `/api/v1/urls` | `UrlRequest` | `201 UrlResponse` + `Location` | 400 |
| GET | `/api/v1/urls/{code}` | – | `200 UrlResponse` | 404 |
| PUT | `/api/v1/urls/{code}` | `UrlRequest` | `200 UrlResponse` | 400, 404 |
| DELETE | `/api/v1/urls/{code}` | – | `204` | 404 |
| GET | `/{code}` | – | `302` to `original_url` | 404, 410 |

`PUT` replaces the whole link: send both fields, and send `"expires_at": null` to remove an expiry.
The short code never changes, so links that have already been shared keep working.

### DTOs
**UrlRequest**
```json
{ "original_url": "https://github.com/ps5-linux/ps5-linux-loader", "expires_at": "2027-06-30T00:00:00Z" }
```
- `original_url`: required, must be `http(s)://`, at most 2048 characters
- `expires_at`: optional, must be in the future; `null` means the link never expires

**UrlResponse**
```json
{
  "url_id": "d7901072-2478-4402-b1b5-0d577dd3bada",
  "short_code": "7lFvoD5",
  "short_url": "http://localhost:8080/7lFvoD5",
  "original_url": "https://github.com/ps5-linux/ps5-linux-loader",
  "click_count": 3,
  "expires_at": null,
  "created_at": "2026-12-01T08:34:25.321526Z",
  "updated_at": "2026-12-01T08:34:28.198182Z"
}
```

**Errors** (Problem Details)
```json
{ "status": 400, "title": "Bad Request", "detail": "Invalid request content.",
  "errors": { "original_url": "must be an http(s) URL" } }
```
`errors` is only present for validation failures. Every other error has `detail` only, for example
`"expires_at must be in the future"` or `"Short URL with id: zzzzzzz not found"`.

## Data model
Table `urls`, created by `src/main/resources/db/changelog/changes/001-create-urls.yaml`:

| Column | Type | Notes |
|---|---|---|
| `url_id` | UUID | PK, `gen_random_uuid()` |
| `short_code` | VARCHAR(10) | unique (`uq_urls_short_code`), also serves as the lookup index |
| `original_url` | TEXT | not null |
| `click_count` | BIGINT | default 0 |
| `expires_at` | TIMESTAMPTZ | nullable |
| `created_at` | TIMESTAMPTZ | default `NOW()` |
| `updated_at` | TIMESTAMPTZ | set by Hibernate on change |
| `is_deleted` | BOOLEAN | soft delete flag, handled by Hibernate `@SoftDelete` |

Hibernate runs with `ddl-auto: validate`, so the app won't start if the entity and the migration disagree.

## Architecture
Each feature lives in its own package, layered the same way:

```
src/main/kotlin/com/iainmosima/shortener/
├── ShortenerApplication.kt
├── WebConfig.kt                       CORS for /api/**
├── common/
│   ├── Exceptions.kt                  NotFound / Gone / BadRequest
│   └── ApiExceptionHandler.kt         exceptions → Problem Details
└── url/
    ├── entity/ShortUrl.kt             JPA entity (soft delete, timestamps)
    ├── schema/urlSchema.kt            request/response DTOs + mapper
    ├── repository/UrlRepository.kt    persistence port (interface)
    ├── infrastructure/UrlRepositoryImpl.kt   Spring Data JPA adapter
    ├── service/UrlService.kt          business rules
    └── handler/
        ├── UrlController.kt           /api/v1/urls CRUD
        └── RedirectController.kt      GET /{code} → 302
```

The flow is handler → service → repository interface → JPA implementation. The service depends only on
the `UrlRepository` interface, so unit tests swap in an in-memory fake with no Spring context and no database.

### Design decisions
- **Short codes**: 7 random base62 characters from `SecureRandom`, which gives 62⁷ ≈ 3.5 trillion combinations.
  Creation retries up to 5 times on a collision, and the unique constraint is the final guard.
  Codes are random, not sequential, so they can't be enumerated.
- **Click counting**: a single SQL `UPDATE … SET click_count = click_count + 1`, so concurrent
  redirects can't lose counts.
- **Redirect route**: `/{code:[0-9A-Za-z]{7}}` only matches exactly 7 alphanumeric characters, so it never
  catches `/api/...` or `/error`.
- **302, not 301**: browsers cache a 301, which would skip the click counter and make edits invisible.

## Tests
```bash
./mvnw test        # needs Docker running, for Testcontainers
```
- `UrlServiceTest`: 10 unit tests against `FakeUrlRepository` covering create, list, get, update, delete, redirect, expiry and validation
- `ShortenerApplicationTests`: starts the full app against a real Postgres container, which proves the migrations match the entity

## Not built yet
Authentication and per-user links, pagination on the list endpoint, custom aliases and rate limiting.
