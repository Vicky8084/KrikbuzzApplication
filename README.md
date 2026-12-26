# Krikbuzz Live

A real-time cricket match centre with AI. Live: https://krikbuzz-pa2o.onrender.com
(free hosting: the first request after idle can take about 2 minutes).

## Features
- Sign up and log in with JWT. Roles `FAN` and `ADMIN`, enforced on the server.
- Ball simulator for match `demo`, looping forever; every ball has an increasing `seq`.
- WebSocket fan-out with replay of missed balls.
- Over predictions with a live leaderboard.
- Fan chat with rate limit (5 per 10 s) and AI moderation.
- Ball-by-ball commentary and "Ask the match".
- Bonus: voice "Ask the match". Speak the question and the answer is read aloud (Web Speech API; Chrome, Edge, Safari).
- Mobile-first web UI served by the same app.

## Stack
Java 21, Spring Boot, PostgreSQL (Neon), native WebSockets, Groq LLM, plain HTML/CSS/JS, Docker on Render.

## Architecture
```
Browser --REST--> controller -> service -> repository -> PostgreSQL
Browser <--WS---- LiveHub <---- events <-- SimulatorService / ChatService / CommentaryService
```
| Package | Role |
|---|---|
| `controller` | HTTP endpoints |
| `service` | Business rules |
| `repository`, `entity` | Database |
| `dto` | Request and response shapes |
| `websocket` | Live fan-out and replay |
| `client` | LLM HTTP client |
| `util` | Pure cricket, prediction, stats and guardrail rules |

## API
All `/api/matches` routes need `Authorization: Bearer <token>`.

| Method and path | Purpose |
|---|---|
| `GET /api/health` | `{"status":"ok"}` |
| `POST /api/auth/signup` `{email,password,name}` | `{token,user}` |
| `POST /api/auth/login` `{email,password}` | `{token,user}` |
| `GET /api/matches`, `GET /api/matches/{id}` | Match list, scoreboard |
| `GET /api/matches/{id}/balls?since=<seq>` | `{balls:[...]}` |
| `WS /ws?matchId=demo&since=<seq>` | `ball`, `commentary`, `chat` messages |
| `GET /api/matches/{id}/predictions/open` | Over open for prediction |
| `POST /api/matches/{id}/predictions` `{innings,over,bucket}` | `0-5`, `6-10`, `11+` |
| `GET /api/matches/{id}/leaderboard` | Leaderboard |
| `GET` and `POST /api/matches/{id}/chat` `{text}` | Chat (422 abusive, 429 too fast) |
| `POST /api/matches/{id}/ask` `{question}` | `{answer}` |
| `POST /api/matches/{id}/simulate` | Bowl one ball (admin only) |

## Design decisions
**Reconnect without losing balls.** The hub registers a fan before reading missed balls from the
database. Live balls queue while the replay is sent, and anything with an already sent `seq` is skipped.

**Slow fans.** Each fan has its own queue. A fan with 1000 pending messages is disconnected and can
return with `since`.

**Prediction lock.** Checking the open over and saving happen under the same lock as ball creation.

**AI cannot invent stats.** For "Ask the match" the model only classifies the question. Java computes
every number from stored balls, and unsupported questions are refused. Commentary lines that contradict
the ball data are rejected.

**AI never blocks the feed.** Each ball goes out at once with a template line. AI lines are generated in
batches in the background, only while someone is watching.

**Moderation.** A word list first, then the model. If the model is unavailable, the word list still applies.

## Limits and what breaks first at 100,000 fans
- One instance holds all sockets, so memory, CPU and bandwidth run out first.
- The rate limiter and live hub are in memory. Scaling out needs Redis pub/sub and shared limits (not built).
- Only one instance may run the simulator. During a deploy, two instances overlap briefly and the unique
  `(match, seq)` constraint rejects the duplicate ball.
- A mass reconnect queries the database once per fan; a cache of recent balls would help.
- The last 30 games of balls are kept; older ones are deleted to fit the free database.
- Free LLM quotas are small. When used up, commentary falls back to templates and moderation to the word list.

## Run locally
Needs Java 21 and PostgreSQL. Do not point a local run at the production database.

| Variable | Meaning |
|---|---|
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | JDBC connection |
| `JWT_SECRET` | At least 32 characters |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | Admin account created at startup |
| `LLM_API_KEY` | Groq key (optional) |

```bash
./mvnw spring-boot:run
```

## Tests
Unit tests (no database needed):
```bash
./mvnw test -Dtest='*RulesTest,FanClientTest,RateLimiterTest,ModerationServiceTest,MatchStatsTest,QuestionRouterTest'
```
Contract tests against a running server:
```bash
BASE_URL=https://krikbuzz-pa2o.onrender.com ./mvnw test -Dtest=ContractTest
```
Load check with 50 WebSocket fans:
```bash
java scripts/WsCheck.java wss://krikbuzz-pa2o.onrender.com
```

Built solo with help from AI coding tools.
