# mbook-quarkus

User, device, profile, and news API for the Cinemas booking platform. Runs on port **8888**
under context path `/mbook-1`.

## What it does

- **User profile** — `GET /rest/user/{user}/{token1}` returns uuid, email, and profilePicture. Protected by `CiphertextFilter` and `CookieFilter`.
- **Device management** — `GET /rest/device/{uuid}` lists all devices registered to a user.
- **Username/email availability** — `GET /rest/newuser/{newuser}` and `GET /rest/newemail/{newemail}` for registration validation.
- **News** — `GET /rest/news/{user}` returns pending notifications. News-event endpoints provide
  summaries, details, mark-read, and delete operations; `/rest/news-settings/screen` reads and
  updates a user's screening-news preference.
- **Realtime notifications** — Kafka consumers read `ios-users-notifications` and
  `ios-movies-notifications2` and publish WebSocket messages at `/ws`. Screening-news delivery
  also depends on the configured active-session lookup and the user's screen-news setting.

## Web flow boundary

- `mbook-quarkus` handles user/profile/device/news APIs (`/rest/user`, `/rest/device`, `/rest/news`, and news settings/events).
- Movie listing, venue/date/seat selection, and checkout APIs are served by `mbooks-quarkus`.
- AngularJS web flow state (`StateService`) lives in `dalogin-quarkus` frontend and is not persisted in `mbook`.

## Architecture

```
dalogin (ServiceClient)
  │  forwards X-Token, Ciphertext, XSRF-TOKEN, TIME_, uuid
  ▼
mbook (:8888, /mbook-1)
  ├── CiphertextFilter ── verifies Ciphertext == token2 header
  ├── CookieFilter ── reconstructs + validates XSRF-TOKEN
  ├── AccountController ── /rest/user, /rest/device, /rest/newuser, /rest/newemail
  ├── NewsController ── /rest/news and /rest/news-events/*
  ├── NewsSettingsController ── /rest/news-settings/screen
  ├── AccountService / NewsService ── controller-to-DAO delegation
  ├── DAO (CDI @ApplicationScoped) ── Hibernate/JPA queries
  ├── Kafka consumers → WebSocketServer
  └── MbooksNewsEventsClient ── mbooks screening/movie details lookup
           ▼
       MySQL login_
```

## REST endpoints

| Path | Method | Auth | Description |
|------|--------|------|-------------|
| `/rest/user/{user}/{token1}` | GET | Ciphertext + Cookie | Get user profile (uuid, email, profilePicture) |
| `/rest/device/{uuid}` | GET | None | List user's devices |
| `/rest/news/{user}` | GET | None | Get pending notification events |
| `/rest/newuser/{newuser}` | GET | None | Check username availability |
| `/rest/newemail/{newemail}` | GET | None | Check email availability |
| `/rest/news-events/summary?includeRead=false` | GET | Gateway `user` header | List the user's news-event summaries |
| `/rest/news-events/details` | POST | Gateway `user` header | Resolve details for event IDs in the JSON body |
| `/rest/news-events/mark-read` | POST | Gateway `user` header | Mark the user's selected events read |
| `/rest/news-events?eventId={id}` | DELETE | Gateway `user` header | Delete the user's event message |
| `/rest/news-settings/screen` | GET, PUT | Gateway `user` header | Read or update the screening-news preference |

## Security filters

| Filter | Applies to | Checks |
|--------|-----------|--------|
| `CiphertextFilter` | paths containing "user" | `Ciphertext` header must equal `token2` header |
| `CookieFilter` | paths containing "user" | Reconstructs XSRF token from `TIME_` + `token2`, validates against `XSRF-TOKEN` cookie |

## Database

Uses MySQL schema **`login_`** via a Quarkus-managed Hibernate `Session` and
`@Transactional` DAO methods. The schema source is
[`k8infra/mysql_8/login.sql`](https://github.com/igeorge0902/k8infra/blob/master/mysql_8/login.sql).

| Entity | Table | Key fields |
|--------|-------|------------|
| `Logins` | logins | id, user, uuid, email, profilePicture |
| `Devices` | devices | id, deviceId, uuid |
| `Tokens` | Tokens | id, deviceId, token1, token2, TIME_ |

## Kafka & WebSocket

- **Consumer**: `KafkaListener` subscribes to `ios-users-notifications` and broadcasts messages to WebSocket clients.
- **Consumer**: `KafkaMoviesListener` subscribes to `ios-movies-notifications2`, persists screening events, and sends screening-news messages only to eligible active devices.
- **WebSocket**: `@ServerEndpoint("/ws")` — Apache proxies `/mbook-1/ws`.

## Environment variables

| Setting | Default / use | Description |
|----------|---------|-------------|
| `quarkus.datasource.jdbc.url` | `application.properties` | Datasource URL; can be overridden with the standard `QUARKUS_DATASOURCE_JDBC_URL` setting |
| `BOOTSTRAP_URL` | `localhost:9092` | Kafka bootstrap server for notification consumers |
| `MBOOKS_BASE_URL` | Configure `quarkus.rest-client.mbooks-news-events.url` | Mbooks base URL for news-event lookups; include `/mbooks-1` |

## Build & Run

Run these commands from this module's directory:

```bash
./mvnw quarkus:dev                   # dev mode on port 8888
./mvnw package -DskipTests           # package for container
podman build -t mbook-quarkus:local .
```

This checkout has no module-local `src/test` suite. Screening-news delivery also requires
the configured active-session endpoint in `dalogin` to be reachable; otherwise those
notifications are skipped.

## Part of the Cinemas platform

| Service | Repo | Role |
|---------|------|------|
| dalogin-quarkus | [igeorge0902/dalogin-quarkus](https://github.com/igeorge0902/dalogin-quarkus) | Auth gateway |
| **mbook-quarkus** | this repo | User/device/news API |
| mbooks-quarkus | [igeorge0902/mbooks-quarkus](https://github.com/igeorge0902/mbooks-quarkus) | Movie/booking/payment API |
| simple-service-webapp-quarkus | [igeorge0902/simple-service-webapp-quarkus](https://github.com/igeorge0902/simple-service-webapp-quarkus) | Image server |
| k8infra | [igeorge0902/k8infra](https://github.com/igeorge0902/k8infra) | Kubernetes manifests, SQL fixes, deploy runbook |
