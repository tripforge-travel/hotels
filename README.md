# hotels

Hotel inventory for TripForge: the hotel catalog, rooms free per night, and room holds placed by `booking`.
Owned by the Shopping team. Java 21, Spring Boot 3.3.

## How it works

- **Catalog** (DocumentDB, database `hotels`, collection `hotels`): hotels with a city code (`NYC`, `LON`, …),
  stars, address, `rooms` TripForge can sell per night and a base `fare` per room per night in the city's currency.
- **Holds** (PostgreSQL, Flyway schema in `src/main/resources/db/migration`): a hold reserves rooms for every
  night of a stay, `[checkIn, checkOut)`. `inventory_days` keeps rooms reserved per hotel and night; those rows
  are locked (in date order) while a hold is placed or freed, so a hotel is never oversold. Rooms free for a
  stay = `rooms` − the busiest night's reservations.
- A hold lasts `holds.ttl` (15 min) unless confirmed; a job every `holds.sweep-interval` expires stale holds.
- `booking.cancelled` (Kafka, consumer group `hotels`): every active hold of the cancelled booking (matched on
  the event's `bookingId`) is released.
- Test data: on first start, when the collection is empty, the catalog is generated from `catalog.seed.*`
  (deterministic; hotels spread evenly over the first `cities` cities).

## API

| Method | Path | Description |
|---|---|---|
| `GET` | `/items?city=NYC&checkIn=2027-03-12&checkOut=2027-03-19&rooms=1&limit=50` | Hotels with `rooms` free every night of the stay (1–30 nights), cheapest first |
| `GET` | `/items/{id}[?checkIn=&checkOut=]` | One hotel; with dates, its rooms free for that stay |
| `POST` | `/holds` | `{"bookingId":"b-1","itemId":"HT00012","checkIn":"2027-03-12","checkOut":"2027-03-19","rooms":1}` → `201` hold; `409` if not enough rooms |
| `POST` | `/holds/{id}/confirm` | `HELD` → `CONFIRMED`; `409` if expired or released |
| `DELETE` | `/holds/{id}` | Releases the hold (idempotent) |

A hotel item: `id`, `name`, `city`, `stars`, `address`, `fare` (per room per night), `currency`, and with dates
`checkIn`, `checkOut`, `nights`, `roomsAvailable`. Errors are RFC 7807 problem details.

## Configuration

| Env / property | Meaning |
|---|---|
| `DB_HOST`, `DB_PORT`, `DB_NAME` | PostgreSQL for holds |
| `DB_USERNAME`, `DB_PASSWORD` | secret `tripforge/perf/hotels/db` |
| `MONGO_URI` | DocumentDB URI without credentials (`tls=true&retryWrites=false`) |
| `MONGO_USERNAME`, `MONGO_PASSWORD` | secret `tripforge/perf/hotels/mongo` (auth source `admin`) |
| `MONGO_TLS_CA_FILE` | the AWS CA bundle (`/certs/rds-ca.pem`) |
| `KAFKA_BOOTSTRAP` | set by the platform |
| `holds.ttl`, `holds.sweep-interval`, `holds.sweep-batch` | hold lifetime and expiry job |
| `catalog.seed.enabled`, `.cities`, `.hotels`, `.random-seed` | test catalog (defaults 10 cities / 200 hotels; perf 50 / 5,000) |

Actuator (port 8080): `health` (liveness/readiness), `info` (git commit), `env`, `prometheus`.
Logs are JSON on stdout with the trace ID from the OpenTelemetry agent.

## Build

```
mvn -B -ntp verify     # target/app.jar
```
Deployed with the platform's `tripforge-service` chart and `deploy/values.yaml` + `deploy/values-perf.yaml`.
