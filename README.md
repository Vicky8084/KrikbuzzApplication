# Krikbuzz Live

A real-time cricket match centre with AI. Live: https://krikbuzz-pa2o.onrender.com
(free hosting: the first request after idle can take about 2 minutes).

See [ARCHITECTURE.md](ARCHITECTURE.md) for the diagrams, data model and trade-offs.

## Test logins
| Role | Email | Password |
|---|---|---|
| Fan | `demo.fan@krikbuzz.com` | `DemoFan123` |

You can also sign up as a new fan. Admin credentials are not published in this public repository; they are
available on request.

## Feature status
| Requirement | Status | Notes |
|---|---|---|
| M1 Auth and roles | Done | JWT, `FAN` / `ADMIN` enforced on the server |
| M2 Live feed and scorecard | Done | Every ball stored with `seq` |
| M3 Realtime and replay | Done | Checked with 50 WebSocket fans on the live link: no gaps or duplicates |
| M4 Predictions and leaderboard | Done | One per fan per over, locked at over start |
| M5 Fan chat | Done | Rate limit and moderation |
| M6a AI commentary | Done, with limits | Template line at once; AI line follows in batches while the free quota lasts |
| M6b Ask the match | Done | Answers computed from stored balls |
| M7 Product quality | Done | Mobile-first UI, loading / empty / error states, keyboard and screen-reader basics |
| G1 Redis, 2 instances | Not built | |
| G2 AI innings summary | Not built | |
| Bonus: voice "Ask the match" | Done | Chrome, Edge, Safari |

## Features
- Sign up and log in with JWT. Roles `FAN` and `ADMIN`, enforced on the server.
- Ball simulator for match `demo`, looping forever; every ball has an increasing `seq`. It pauses after 10 minutes with no one using the match, and resumes on the next request.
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

**AI cannot invent stats.** For "Ask the match", common questions are matched by strict keyword patterns;
for the rest the model only classifies the question. Java computes every number from stored balls, and
unsupported questions are refused. Commentary lines that contradict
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

All variables are listed in [`.env.example`](.env.example).

```bash
cp .env.example .env
set -a; source .env; set +a
./mvnw spring-boot:run
```
Edit `.env` before the second command. Then open http://localhost:8080.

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

## AI usage log
Built solo. Claude (Anthropic) was the AI tool used, and it wrote most of the code. I set the direction
(Java Spring Boot, layered architecture, small parts), added each part to the project, ran and tested it,
set up the database and deployment, and pushed the commits.

| Date | AI helped with | What I ran or checked |
|---|---|---|
| 22 Dec | Project setup, auth with JWT and roles | Setup errors fixed, auth run locally |
| 24 Dec | Layered refactor, simulator, scoreboard, WebSocket replay, Dockerfile, predictions, chat, moderation | Local and live tests, 50-fan WebSocket check |
| 25 Dec | Commentary, Ask the match, web UI, contract tests, LLM quota fix | Contract tests on the live link, browser checks |
| 26 Dec | Voice Ask, more Ask questions, documentation | Voice and Ask on the live link |

Problems found by testing and then fixed: AI commentary describing events that did not happen (stricter
guard rules), a Hinglish question being refused (prompt and keyword patterns), and the free LLM quota
running out (bigger batches, backup model, keyword-first answers).

AI inside the product: a Groq-hosted LLM for commentary, question classification and chat moderation.
