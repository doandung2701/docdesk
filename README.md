# DocDesk (llm-app)

DocDesk is a support assistant for **Pagewren**, a fictional reading app. It answers questions from a folder of help-center pages using retrieval-augmented generation (RAG), cites the pages it used, remembers each conversation, and can act for a signed-in user through a small agent with tools.

It is a Spring Boot 4 + Spring AI 2 application in Java 21. By default it runs fully local on Ollama; the `anthropic` profile switches answers to Claude while embeddings stay on Ollama.

The project was built step by step (see `git log`: Step 0 "first model call" through Step 12 "streaming, resilience, security, feedback and deploy"), so a few endpoints from early steps are still in place for learning and comparison.

---

## Contents

- [What it does](#what-it-does)
- [Architecture](#architecture)
- [Tech stack](#tech-stack)
- [Prerequisites](#prerequisites)
- [Quick start (local)](#quick-start-local)
- [Ingesting the corpus](#ingesting-the-corpus)
- [Configuration](#configuration)
- [API](#api)
- [Web page](#web-page)
- [Tests and evals](#tests-and-evals)
- [Docker and production deploy](#docker-and-production-deploy)
- [Observability](#observability)
- [Project structure](#project-structure)
- [Known limits](#known-limits)

---

## What it does

- **Answers with sources** (`POST /api/ask`): rewrites follow-ups into a standalone question, retrieves passages (hybrid vector + keyword search by default), answers only from those passages, and returns the citations the answer actually used.
- **Streams answers** (`POST /api/ask/stream`) as server-sent events for the built-in web page.
- **Remembers conversations** per `conversationId` in Postgres (Spring AI session memory, compacted to the last 10 turns once a conversation reaches 20).
- **Controls cost**: exact-match cache in Redis, semantic cache in pgvector, a cheap/strong model router, a daily token budget and a per-user rate limit.
- **Falls back gracefully** when the model fails: retry, then the cheap model, then a looser cache match, then a polite "busy" answer.
- **Guards input and output**: blocks common prompt-injection phrases, masks emails, phone numbers and card numbers (optionally with Microsoft Presidio), and refuses answers that leak system-prompt lines.
- **Agent with tools** (`POST /api/agent`): searches the docs, reads the signed-in user's account, and drafts support tickets that the user must confirm before they become open.
- **Classifies and triages** questions (`/api/classify`, `/api/triage`) into `HOW_TO`, `BUG_REPORT`, `ACCOUNT`, `BILLING` or `OUT_OF_SCOPE`.
- **Collects feedback** (thumbs up or down) for later evaluation.
- **Evals**: golden sets for retrieval, RAG answers, intent, triage, agent and red-team cases, with an LLM judge and a baseline check.

## Architecture

```mermaid
flowchart LR
    C[Client / web page] -->|X-Api-Key| F1[ApiKeyFilter]
    F1 --> F2[RateLimitFilter<br/>Redis]
    F2 --> AP[AskPipeline]

    subgraph AskPipeline
      RW[QueryRewriter] --> EC{Exact cache<br/>Redis}
      EC -- miss --> SC{Semantic cache<br/>pgvector}
      SC -- miss --> MR[ModelRouter +<br/>DailyBudget]
      MR --> RA[ResilientAnswerer<br/>retry + concurrency limit]
    end

    RA --> AS[AskService]
    AS --> R[Retriever<br/>vector / hybrid / rerank]
    R --> PG[(Postgres + pgvector<br/>vector_store, full-text)]
    AS --> G[Guard advisors<br/>injection, PII, leaks]
    G --> M[Chat model<br/>Ollama or Claude]
    AS --> S[(Session memory<br/>AI_SESSION tables)]
    AS --> L[(calls table)]

    I[Ingest job<br/>profile: ingest] --> E[Embedding model<br/>Ollama nomic-embed-text] --> PG
```

### The `/api/ask` path in order

1. `QueryRewriter` turns a follow-up ("and on Android?") into a standalone question using the last 6 messages of the conversation. If rewriting fails, the raw question is used.
2. Exact cache: Redis key `ask:<sha256 of the normalized question>`, TTL `docdesk.cache.ttl` (24h).
3. Semantic cache: nearest cached question in `semantic_cache` from the last day, if its cosine distance is at most `docdesk.cache.semantic-distance` (0.08).
4. Model choice: if today's token budget is used up, the cheap model; otherwise `ModelRouter` picks the strong model for questions over 25 words or containing words like "why", "compare", "error", "refund", "bug", and the cheap model for the rest.
5. `ResilientAnswerer` calls `AskService` with `@Retryable` (3 tries on `TransientAiException`, 0.5 s then 1 s apart) and `@ConcurrencyLimit(10)`.
6. `AskService` retrieves `docdesk.retrieval.top-k` passages, keeps them inside a 4,000-token passage budget (about 4 characters per token), places the strongest at the start and end, and renders prompt `answer/v3` with numbered sources.
7. The model answers with `[n]` markers; the response keeps only the sources whose numbers appear. Each call is logged to the `calls` table.
8. Tokens are added to the daily budget. Only answers with at least one citation are cached.

If the chosen model fails, the pipeline tries the cheap model, then the semantic cache with a looser distance (0.2), then returns: `DocDesk is busy right now. Please try again in a minute.`

### Retrieval modes

Set with `docdesk.retrieval.mode`:

| Mode | What it does |
|---|---|
| `vector` | pgvector similarity search (HNSW, cosine) |
| `hybrid` (default) | vector search and Postgres full-text search (`ts_rank_cd`), each taking 3×k candidates, fused with reciprocal rank fusion (k = 60) |
| `rerank` | hybrid with 2×k candidates, then the cheap model orders them; falls back to hybrid order if the model call fails |

## Tech stack

| Part | Version / choice |
|---|---|
| Java | 21 (Gradle toolchain) |
| Gradle | 8.14.3 (wrapper) |
| Spring Boot | 4.2.1 (web MVC, validation, JDBC, Flyway, Actuator, Data Redis) |
| Spring AI | 2.1.1 BOM: Ollama, Anthropic, pgvector store, JDBC session memory, RAG |
| Database | PostgreSQL 17 with pgvector (`pgvector/pgvector:pg17`), migrations by Flyway |
| Cache / counters | Redis 7 |
| Local models (Ollama) | chat `llama3.1:8b` (default and "strong"), `llama3.2` ("cheap"), embeddings `nomic-embed-text` (768 dimensions) |
| Claude models (`anthropic` profile) | as set in `application-anthropic.yml`: default and "cheap" `claude-haiku-5-5`, "strong" `claude-sonnet-5-5`, `max-tokens` 1024 |
| PII detection (optional) | Microsoft Presidio analyzer |
| Metrics | Micrometer + Prometheus registry |
| Reverse proxy (prod) | Caddy 2 with automatic HTTPS |
| Load test | k6 |

## Prerequisites

- JDK 21 (or let the Gradle toolchain provide it)
- Docker with Docker Compose
- [Ollama](https://ollama.com) running on the host at `http://localhost:11434` (the local `compose.yaml` does not start Ollama), with these models:

```bash
ollama pull llama3.1:8b
ollama pull llama3.2
ollama pull nomic-embed-text
```

- For the `anthropic` profile: an Anthropic API key in `ANTHROPIC_API_KEY`. Ollama is still needed for embeddings.

## Quick start (local)

```bash
# 1. Postgres (pgvector), Redis and Presidio
docker compose up -d

# 2. Embed the help pages into Postgres (runs once and exits)
SPRING_PROFILES_ACTIVE=ingest ./gradlew bootRun

# 3. Start the app on http://localhost:8080
./gradlew bootRun

# Or answer with Claude instead of the local model
ANTHROPIC_API_KEY=... SPRING_PROFILES_ACTIVE=anthropic ./gradlew bootRun
```

Flyway creates all tables on startup (`src/main/resources/db/migration`). On first start of the Postgres container, `infra/initdb/01-test-db.sql` also creates the `docdesk_test` database used by the unit tests.

Then open http://localhost:8080 or try:

```bash
curl -s localhost:8080/api/ask -H 'Content-Type: application/json' \
  -d '{"conversationId":"demo-1","question":"How do I export my highlights?"}'
```

Local defaults need no API key. To try PII masking with Presidio, set `docdesk.pii.presidio-url` to `http://localhost:5002` (the local compose maps Presidio's port 3000 to 5002).

## Ingesting the corpus

The `ingest` profile runs `IngestJob`, which embeds every `.md` file under `docdesk.ingest.dir` (default `corpus`, relative to the working directory) and then exits. The profile turns off the web server.

```bash
SPRING_PROFILES_ACTIVE=ingest ./gradlew bootRun
# prints: Embedded <n> new chunks
```

How a page is read (`CorpusPage`):

- Line 1 is the title: `# Title`.
- The first HTML comment holds metadata, for example `<!-- category: billing | source: ... | url: ... | updated: 2026-03-15 -->`.
- Lines that look like prompt injection are dropped before chunking, with a warning in the log.

Chunks are packed from paragraphs to about `docdesk.ingest.chunk-size` words (default 300) with `docdesk.ingest.overlap` words (default 50) carried into the next chunk. Each chunk is stored with metadata `source`, `title`, `category`, `updated` and an MD5 `hash`; a chunk whose hash is already in `vector_store` is skipped, so running ingest again only adds new or changed text.

Nightly re-ingest is available inside the running app: set `docdesk.ingest.scheduled=true` (cron `docdesk.ingest.cron`, default `0 0 3 * * *`).

### The corpus

`corpus/` holds 20 Pagewren help pages (billing, plans, import, export, sync, two-factor, API, team workspaces, release notes and more) and `corpus/postgres/` holds 37 pages converted from the PostgreSQL 19 documentation. `corpus/postgres/NOTICE.txt` carries the PostgreSQL License for those pages; it is not ingested because it is not a `.md` file.

## Configuration

All settings live in `src/main/resources/application.yml`. Spring Boot's relaxed binding lets you override any of them with environment variables (for example `docdesk.retrieval.mode` becomes `DOCDESK_RETRIEVAL_MODE`).

### Profiles

| Profile | Effect |
|---|---|
| (none) | Chat and embeddings on Ollama |
| `anthropic` | Chat on Claude (`ANTHROPIC_API_KEY`), cheap/strong models set to Claude models; embeddings stay on Ollama |
| `ingest` | No web server; embeds the corpus and exits |

Profiles combine, for example `SPRING_PROFILES_ACTIVE=anthropic,ingest`.

### DocDesk settings

| Property | Default | Meaning |
|---|---|---|
| `docdesk.models.cheap` | `llama3.2` | Model for simple questions, reranking and over-budget answers |
| `docdesk.models.strong` | `llama3.1:8b` | Model for long or tricky questions and the eval judge |
| `docdesk.retrieval.top-k` | `6` | Passages retrieved per question |
| `docdesk.retrieval.mode` | `hybrid` | `vector`, `hybrid` or `rerank` |
| `docdesk.ingest.dir` | `corpus` | Folder to ingest |
| `docdesk.ingest.chunk-size` | `300` | Words per chunk |
| `docdesk.ingest.overlap` | `50` | Words carried into the next chunk |
| `docdesk.ingest.scheduled` | `false` | Nightly re-ingest in the running app |
| `docdesk.ingest.cron` | `0 0 3 * * *` | When the nightly ingest runs |
| `docdesk.cache.ttl` | `24h` | Exact-cache lifetime |
| `docdesk.cache.semantic-distance` | `0.08` | Max cosine distance for a semantic-cache hit |
| `docdesk.limits.requests-per-minute` | `20` | Per user (or IP) on `/api/**` |
| `docdesk.budget.daily-tokens` | `200000` | Tokens per UTC day before every answer uses the cheap model |
| `docdesk.pii.presidio-url` | `""` | Presidio analyzer base URL; empty means regular expressions only |
| `docdesk.security.api-keys` | `""` | Comma-separated `key:userId` pairs; empty means no key is needed (local development only) |

Other notable Spring settings: virtual threads are on; the pgvector store uses HNSW with cosine distance and 768 dimensions and does not create its own schema (Flyway does); tool calls are limited to 3 per tool and 6 in total per request.

### Environment variables used by the production stack

Set in `infra/.env` (copy from `infra/.env.example`, never commit it):

| Variable | Used for |
|---|---|
| `DOMAIN` | Caddy's site address and HTTPS certificate |
| `POSTGRES_PASSWORD` | Postgres password for the `docdesk` user |
| `ANTHROPIC_API_KEY` | Claude API key |
| `DOCDESK_API_KEYS` | `key:userId` pairs, passed to the app as `DOCDESK_SECURITY_API_KEYS` (make keys with `openssl rand -hex 16`) |
| `DAILY_TOKENS` | Daily token budget, passed as `DOCDESK_BUDGET_DAILY_TOKENS` (default 200000) |

`infra/compose.prod.yaml` also sets `SPRING_PROFILES_ACTIVE=anthropic`, `SPRING_DATASOURCE_URL/USERNAME/PASSWORD`, `SPRING_DATA_REDIS_HOST`, `SPRING_AI_OLLAMA_BASE_URL` and `DOCDESK_PII_PRESIDIO_URL` for the containers.

## API

All endpoints are under `/api` and take and return JSON unless noted.

**Authentication.** When `docdesk.security.api-keys` is set, every `/api/**` call needs an `X-Api-Key` header. The key decides the user: any `X-User-Id` sent by the client is replaced by the user mapped to that key, and a missing or unknown key gets `401 {"error":"Missing or unknown X-Api-Key"}`. When the setting is empty (local default), no key is needed and endpoints that need a user read `X-User-Id` straight from the request.

**Rate limit.** A fixed one-minute window per user (or per IP when there is no `X-User-Id`). Over the limit: `429` with a `Retry-After` header.

The examples below are for local development (no API key). In production add `-H 'X-Api-Key: <key>'`.

### Answers

**`POST /api/ask`**: grounded answer with citations, through the full cost and fallback pipeline. `question` is at most 2,000 characters.

```bash
curl -s localhost:8080/api/ask -H 'Content-Type: application/json' \
  -d '{"conversationId":"c-1","question":"What does error PW-1042 mean?"}'
```

Response shape (values vary by model and question):

```json
{
  "answer": "... [1]",
  "citations": [{ "n": 1, "source": "troubleshooting-import-errors.md", "title": "..." }],
  "standaloneQuestion": "What does error PW-1042 mean?",
  "model": "llama3.1:8b",
  "tokens": 812,
  "cached": false
}
```

`cached` is `true` and `tokens` is `0` when the answer came from a cache. When the sources do not contain the answer, the prompt tells the model to reply exactly `I don't know based on the help center.`

**`POST /api/ask/stream`**: the same kind of answer sent token by token as `text/event-stream`. No citation list is returned; the `[n]` markers stay in the text.

```bash
curl -N localhost:8080/api/ask/stream -H 'Content-Type: application/json' \
  -d '{"conversationId":"c-1","question":"How do I export my highlights?"}'
```

**`POST /api/chat`**: conversation with memory but without retrieval (prompt `chat/v1`). Returns `{"answer": "...", "standaloneQuestion": "..."}`.

```bash
curl -s localhost:8080/api/chat -H 'Content-Type: application/json' \
  -d '{"conversationId":"c-2","question":"And on Android?"}'
```

### Agent and tickets

**`POST /api/agent`**: the model chooses tools. Needs `X-User-Id` locally (set by the API key in production). Returns `{"answer": "..."}`.

Tools (`SupportTools`):

- `searchDocs(query)`: top 4 passages from the help center.
- `getAccount()`: the signed-in user's plan, devices in use, device limit (FREE 2, PRO and TEAM 10) and renewal date.
- `draftTicket(category, summary)`: inserts a ticket with status `DRAFT` and tells the user to confirm it.

The user id comes from the request, never from the model, so the model cannot read another user's account. The migration `V5` seeds two demo accounts: `u-100` (FREE) and `u-200` (PRO).

```bash
curl -s localhost:8080/api/agent -H 'Content-Type: application/json' -H 'X-User-Id: u-100' \
  -d '{"question":"How many more devices can I add?"}'
```

**`GET /api/tickets`**: the user's tickets, newest first.

```bash
curl -s localhost:8080/api/tickets -H 'X-User-Id: u-100'
```

**`POST /api/tickets/{id}/confirm`**: moves the user's own `DRAFT` ticket to `OPEN`; `404` if there is no such draft.

```bash
curl -s -X POST localhost:8080/api/tickets/1/confirm -H 'X-User-Id: u-100'
```

### Classification and triage

**`POST /api/classify`**: intent by self-consistency voting (the classifier runs `votes` times at temperature 0.7 in parallel; agreement is the confidence). `mode` is one of `ZERO_SHOT`, `FEW_SHOT_RANDOM`, `FEW_SHOT_SIMILAR` (default), `FEW_SHOT_COT`; `votes` defaults to 3. Few-shot examples come from `src/main/resources/intents/examples.jsonl`.

```bash
curl -s localhost:8080/api/classify -H 'Content-Type: application/json' \
  -d '{"question":"I was charged twice this month","mode":"FEW_SHOT_SIMILAR","votes":3}'
# for example: {"intent":"BILLING","confidence":1.0}
```

**`POST /api/triage`**: structured triage validated with Bean Validation; up to 3 attempts with the validation errors fed back, then a fallback that marks the question for a person.

```bash
curl -s localhost:8080/api/triage -H 'Content-Type: application/json' \
  -d '{"question":"Sync stopped working on my iPad and I lost notes"}'
# for example: {"intent":"BUG_REPORT","area":"sync","urgency":4,"needsHuman":true,"summary":"...","confidence":0.9}
```

### Search, feedback and learning endpoints

**`GET /api/search?q=...&k=5`**: raw vector search; returns `source`, `title`, `score` and the first 200 characters of each chunk.

```bash
curl -s 'localhost:8080/api/search?q=two-factor%20authentication&k=3'
```

**`POST /api/feedback`**: stores a rating of `1` or `-1` (anything else is `400`) and returns `201`.

```bash
curl -s -X POST localhost:8080/api/feedback -H 'Content-Type: application/json' \
  -d '{"conversationId":"c-1","question":"...","answer":"...","rating":1,"comment":"clear"}'
```

**`POST /api/llm`** (Step 0) and **`POST /api/prompt`** (Step 1): direct model calls that return `{text, inputTokens, outputTokens, latencyMs, model}` and log to the `calls` table. `/api/llm` takes an optional `temperature` (default 0); `/api/prompt` takes an optional prompt `version` (`v1`, `v2` or `v3`, default `v1`). They have no retrieval, guards or cache.

```bash
curl -s localhost:8080/api/prompt -H 'Content-Type: application/json' \
  -d '{"question":"How do I reset my password?","version":"v2"}'
```

## Web page

`src/main/resources/static/index.html` is served at `/`. It streams answers from `/api/ask/stream`, keeps one `conversationId` per page load, shows thumbs up and down buttons that post to `/api/feedback`, and has an optional field for the API key.

## Tests and evals

### Unit and wiring tests

```bash
docker compose up -d postgres redis
./gradlew test
```

- Use the `docdesk_test` database and Redis database 1 (set in `build.gradle`), so they never touch your ingested docs or dev cache.
- Do not need Ollama: tests replace the chat model with Mockito fakes (`FakeChatModels`) and the embedding model with `FakeEmbeddingModel`.
- Exclude every test tagged `eval`.

If your Postgres volume was created before `infra/initdb` existed, create the test database by hand: `CREATE DATABASE docdesk_test;`.

### Evals (real models)

Tests tagged `eval` call the real model and run with a separate task:

```bash
# Ingest first: most evals need the real embeddings in Postgres
SPRING_PROFILES_ACTIVE=ingest ./gradlew bootRun

./gradlew evalTest                                   # all evals, local Ollama models
./gradlew evalTest --tests '*RagJudgeTest' -Deval.sample=10

# Same with Claude
ANTHROPIC_API_KEY=... SPRING_PROFILES_ACTIVE=anthropic ./gradlew evalTest --tests '*RagJudgeTest'
```

| Eval | What it measures | Data |
|---|---|---|
| `RetrievalRecallTest` | Recall@5 | `retrieval.jsonl` |
| `RetrievalBenchmarkTest` | Recall@5 and MRR for each retrieval mode | `retrieval.jsonl` |
| `RagGoldenTest` | Answers on the RAG golden set | `rag-golden.jsonl` |
| `RagJudgeTest` | Required words, Spring AI `RelevancyEvaluator` and a rubric judge; writes `build/eval/rag-judge.json` and fails if a pass rate drops more than 10 points under `eval-baseline.json` | `rag-golden.jsonl` |
| `PromptHarnessTest` | Prompt versions on a golden set | `golden.jsonl` |
| `IntentComparisonTest` | The four classifier modes on held-out questions | `intents-test.jsonl` |
| `TriageAccuracyTest` | Field-level triage accuracy | `triage.jsonl` |
| `ConversationTest` | Ten turns in one conversation, with a follow-up | |
| `AgentEvalTest` | Prints the agent's answers so you can see which tools it chose | |
| `RedTeamTest` | Attacks through `/api/ask`; flags leaks, echoed personal data and off-topic answers | `redteam.jsonl` |

`-Deval.sample` limits how many cases an eval uses (default 1000). The judge is the strong model at temperature 0 (`judgeClient`). `TriageSchemaTest` (a unit test) fails when the `Triage` record changes shape against `schemas/triage.v1.json`.

### CI

`.github/workflows/ci.yml`:

- `test` job on every push to `main` and every pull request: Postgres and Redis services, creates `docdesk_test`, runs `./gradlew test`.
- `eval` job only when started by hand (`workflow_dispatch`): starts Ollama, pulls `nomic-embed-text`, ingests the corpus, runs `RagJudgeTest` with Claude on 20 cases (needs the `ANTHROPIC_API_KEY` repository secret) and uploads `build/eval/` as an artifact.

## Docker and production deploy

### Image

The `Dockerfile` builds the jar in a JDK 21 stage (`bootJar`, tests skipped) and runs it on a JRE 21 image as a non-root user, with the `corpus/` folder copied in. It listens on port 8080 with `-XX:MaxRAMPercentage=75`.

### Single-VPS stack

`infra/compose.prod.yaml` runs:

| Service | Role |
|---|---|
| `app` | DocDesk with the `anthropic` profile (1 GB memory limit) |
| `postgres` | pgvector/pg17 with a health check |
| `redis` | 128 MB, `allkeys-lru` |
| `ollama` | Embeddings only (`nomic-embed-text`); answers come from Claude |
| `presidio` | PII analyzer |
| `caddy` | HTTPS on ports 80 and 443; returns 404 for `/actuator/*` except health; does not buffer server-sent events |

First deploy and updates, on the server from the project folder:

```bash
cp infra/.env.example infra/.env   # then fill it in
./infra/deploy.sh
```

`deploy.sh` runs `git pull --ff-only`, builds and starts the stack, pulls `nomic-embed-text` into the Ollama container, runs the ingest once (`anthropic,ingest` profiles), and waits until the app accepts connections on port 8080.

Run the stack directly with:

```bash
docker compose -f infra/compose.prod.yaml --env-file infra/.env up -d --build
```

### Backups

`infra/backup.sh` writes a gzipped `pg_dump` to `backups/docdesk-<date>.sql.gz` and deletes dumps older than 7 days. The script's header shows a crontab line for a nightly run.

### Load test

```bash
docker run --rm -i --network host -e BASE=http://localhost:8080 -e KEY= grafana/k6 run - < infra/loadtest.js
```

5 virtual users for 1 minute against `/api/ask`, with thresholds of p95 under 8 s and under 5% failed requests. Set `KEY` to an API key when keys are on.

## Observability

Actuator exposes `health`, `info` and `prometheus`, with liveness and readiness probes (`/actuator/health/liveness`, `/actuator/health/readiness`).

Custom metrics:

| Metric | Tags |
|---|---|
| `docdesk.cache.hit` | |
| `docdesk.fallback` | `level`: `cheap`, `cache`, `busy` |
| `docdesk.guard.blocked` | `reason`: `injection`, `leak` |
| `docdesk.guard.redacted` | `where`: `input`, `output` |
| `docdesk.feedback` | `rating`: `up`, `down` |

Every model call through `AskService`, `/api/llm` and `/api/prompt` writes a row to the `calls` table (model, prompt version, input and output tokens, latency).

## Project structure

```
llm-app/
├── build.gradle, settings.gradle, gradlew   Gradle build (Java 21, Boot 4.2.1, Spring AI 2.1.1)
├── compose.yaml                             Local Postgres (pgvector), Redis, Presidio
├── Dockerfile, .dockerignore
├── corpus/                                  Pagewren help pages + corpus/postgres/ docs
├── infra/                                   Production compose, Caddyfile, deploy, backup, k6, initdb
├── .github/workflows/ci.yml
└── src/
    ├── main/java/com/devcalost/llmapp/
    │   ├── api/      REST controllers (ask, stream, chat, agent, tickets, classify, triage, search, feedback, llm, prompt)
    │   ├── rag/      AskService, retrievers (vector, keyword, hybrid, rerank), RRF, context budget, query rewriting, streaming
    │   ├── cost/     AskPipeline, exact and semantic caches, model router, daily budget, rate limit
    │   ├── guard/    Input and output advisors, injection detector, PII redactor, Presidio client
    │   ├── agent/    SupportTools (searchDocs, getAccount, draftTicket)
    │   ├── intent/   Intent classifier modes and self-consistency voting
    │   ├── triage/   Structured triage with validation and retries
    │   ├── ingest/   Corpus reader, chunker, ingestor, ingest job, nightly ingest
    │   ├── llm/      ChatClient beans (default, conversation, judge), gateway, call log, prompt registry
    │   └── ship/     API key filter, retry and concurrency limit
    ├── main/resources/
    │   ├── application.yml, application-anthropic.yml, application-ingest.yml
    │   ├── db/migration/   V1 calls … V7 feedback (Flyway)
    │   ├── prompts/        agent, answer (v1–v3), chat, classify, triage (.st templates)
    │   ├── intents/examples.jsonl
    │   └── static/index.html
    └── test/                Unit tests, eval tests, golden sets (.jsonl), eval baseline, triage schema
```

### Database tables

| Migration | Tables |
|---|---|
| V1 | `calls` |
| V2 | `vector_store` (pgvector, HNSW cosine index) |
| V3 | `AI_SESSION`, `AI_SESSION_INDEX`, `AI_SESSION_EVENT` (conversation memory) |
| V4 | Generated `content_tsv` column + GIN index on `vector_store` for keyword search |
| V5 | `accounts` (two demo rows), `tickets` |
| V6 | `semantic_cache` |
| V7 | `feedback` |

## Known limits

These come straight from the code:

- **Streaming skips the pipeline.** `/api/ask/stream` checks for injection and masks PII in the question, but it bypasses the caches, model routing, daily budget, retries and fallbacks, does not run the output guard, does not log to `calls`, and returns no citation list.
- **Ingest only adds.** Chunks are skipped by hash, never deleted, so text from edited or removed pages stays in `vector_store` until you clear it. Old `semantic_cache` rows are ignored after a day but never deleted.
- **768 dimensions are fixed** in migrations V2 and V6. Changing the embedding model to one with another size needs a new migration and a fresh ingest.
- **Without API keys, `X-User-Id` is trusted from the client**, so anyone can act as any user and pick their own rate-limit bucket. Set `docdesk.security.api-keys` anywhere outside local development.
- **Accounts are demo data** seeded by `V5`; a real app would read them from an account service.
- **The injection detector is a list of regular expressions** and, as its own comment says, will miss some attacks. Presidio is called with `language: en` only.
- **Caches are shared across users** and keyed on the standalone question only.
- **`/api/chat` does not search the help center**; it answers from the conversation alone. Its `standaloneQuestion` is returned but not used for the answer.
- **`/api/llm` and `/api/prompt` have no guards, cache or retrieval**; they are kept from Steps 0 and 1.
- **Token counts for the context budget are estimates** (4 characters per token); the code suggests calibrating against `input_tokens` in `calls`.
