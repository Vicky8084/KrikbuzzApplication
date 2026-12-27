# Architecture

One Spring Boot application serves the web UI, the REST API and the WebSocket hub. PostgreSQL stores users,
balls, predictions and chat.

## Components

```mermaid
flowchart LR
    UI["Browser<br/>HTML, CSS, JS"]
    subgraph APP["Spring Boot application"]
        SEC["Security filter<br/>JWT"]
        CTL["Controllers"]
        SVC["Services"]
        SIM["SimulatorService<br/>one ball every 2 s"]
        HUB["LiveHub<br/>WebSocket"]
        REPO["Repositories"]
    end
    DB[("PostgreSQL")]
    LLM["Groq LLM"]

    UI -- REST --> SEC --> CTL --> SVC --> REPO --> DB
    SIM --> REPO
    SIM -- ball event --> SVC
    SIM -- ball event --> HUB
    SVC -- chat and commentary events --> HUB
    HUB -- replay query --> SVC
    HUB -- live messages --> UI
    SVC -- commentary, moderation, classification --> LLM
```

A new ball is saved first and then published as an in-process event. The hub sends it to fans, the scoring
service scores predictions when an over ends, and the commentary service queues it for an AI line.

## Reconnect and replay

```mermaid
sequenceDiagram
    participant C as Client
    participant H as LiveHub
    participant D as Database
    C->>H: connect /ws?matchId=demo&since=42
    H->>H: register fan, hold live balls in its queue
    H->>D: balls with seq greater than 42
    D-->>H: missed balls in order
    H-->>C: missed balls
    H-->>C: queued and new balls, skipping any seq already sent
```

## Data model

```mermaid
erDiagram
    users {
        long id PK
        string email UK
        string password_hash
        string name
        string role
    }
    balls {
        long id PK
        string match_id
        long seq
        int game_no
        int innings
        int over_no
        int ball_no
        string batter
        string bowler
        int runs
        int extras
        string extra_type
        boolean wicket
        int total_runs
        int total_wickets
        int legal_balls
        int target
        string commentary
    }
    predictions {
        long id PK
        long user_id
        string user_name
        string match_id
        int game_no
        int innings
        int over_no
        string bucket
        int points
    }
    chat_messages {
        long id PK
        long user_id
        string user_name
        string match_id
        string text
        timestamp created_at
    }
    users ||--o{ predictions : makes
    users ||--o{ chat_messages : writes
```

- `balls`: unique on `(match_id, seq)`.
- `predictions`: unique on `(user_id, match_id, game_no, innings, over_no)`; `points` is empty until scored.
- The links from `user_id` to `users` are logical; there is no database foreign key.
- Each ball stores the running totals, so the scoreboard reads the latest ball.

## Trade-offs

| Choice | Why | Cost |
|---|---|---|
| One instance, in-process events | Simple, fast to build and deploy | Cannot scale out without Redis pub/sub |
| Native WebSocket with a queue per fan | Full control of ordering and replay; a slow fan does not block others | Fans over 1000 pending messages are disconnected |
| In-memory rate limiter | No extra service | Resets on restart; per instance only |
| Stateless JWT | No server session | A token cannot be revoked before it expires (7 days) |
| `/ws` without a token | It only sends data to the client; all writes go through authenticated REST | Anyone can read the live feed and chat |
| Keyword patterns first, then the LLM, for Ask | Saves quota and works when the LLM is down | Only known wordings work without the LLM |
| Commentary in batches | Fits the free LLM quota | AI lines arrive late; template shown until then |
| Moderation allows messages if the LLM is down | Chat keeps working | Only the word list applies then |
| Keep 30 games of balls | Fits the free database | Older balls cannot be replayed |
| Simulator pauses when the match has had no use for 10 minutes | Lets the free database sleep, so it stays up through January | No balls are bowled while nobody is there |
| `ddl-auto=update` | No migration setup | Not suitable for production schema changes |
| Plain HTML, CSS, JS | One deploy, no build step, same origin | Less structure than a framework |

## What breaks first at 100,000 fans

1. The single instance: memory for the sockets, and CPU and bandwidth to send each ball to every fan.
2. The database during a mass reconnect, because each fan runs a replay query.

The next steps would be several instances behind a load balancer, Redis pub/sub between them, the simulator
on one worker only, shared rate limits, and a cache of recent balls. Only 50 concurrent fans have been tested.
