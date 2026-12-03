# Kanban: real-time collaborative task board

A full-stack Trello-style app. Users sign up, create boards, invite teammates, and drag cards between lists. Changes appear instantly for everyone on the board.

**Stack:** Java 17, Spring Boot 3 (Web, Data JPA, Security, WebSocket), PostgreSQL, JWT, React + Vite, Docker, GitHub Actions.

## Run it

**With Docker (one command)**
```
docker compose up --build
```
Open http://localhost:3000. API runs on http://localhost:8080.

**Locally**
```
# 1. database
docker run -d --name kanban-db -e POSTGRES_DB=kanban -e POSTGRES_USER=kanban -e POSTGRES_PASSWORD=kanban -p 5432:5432 postgres:16
# 2. backend
cd backend && mvn spring-boot:run
# 3. frontend
cd frontend && npm install && npm run dev
```
Open http://localhost:5173. Run backend tests with `mvn test` (uses in-memory H2).

## Architecture
```
React (Vite) ──REST + JWT──▶ Spring Boot ──JPA──▶ PostgreSQL
     ▲                            │
     └────── STOMP/WebSocket ◀────┘  "board changed" events
```
- `web/`: REST controllers and DTO records
- `service/`: business rules, membership checks, transactions
- `security/`: JWT filter, Spring Security config, WebSocket config
- `model/`, `repo/`: JPA entities and Spring Data repositories

## Design decisions
- **Fractional card ordering.** Each card has a `position` double. Dropping a card between two others sets its position to their midpoint, so a move updates one row instead of renumbering the whole list. (Production hardening: rebalance positions when the gap gets too small.)
- **Notify after commit.** The server publishes a WebSocket event only after the DB transaction commits, so clients that refetch never read stale data.
- **Event + refetch sync.** Clients receive a small "changed" message and reload the board. Simple and consistent; swap in granular events if boards get large.
- **Authorization at the service layer.** Every board, list, and card operation checks board membership (403 otherwise).
- **Stateless auth.** BCrypt password hashes and signed JWTs; no server session.

## Known limitations / next steps
- Replace `ddl-auto: update` with Flyway migrations
- Authenticate the WebSocket handshake (the topic only carries a "changed" ping, no data)
- Add JWT refresh tokens, rate limiting on `/api/auth/**`, and Redis caching for board reads
- Add roles (owner / editor / viewer), card due dates and labels, an activity log
- Replace native HTML5 drag and drop with `@dnd-kit` for touch support
- Add frontend tests (Vitest + Testing Library) and a k6 load test
