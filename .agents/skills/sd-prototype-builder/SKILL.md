---
name: sd-prototype-builder
description: Turns any system design problem or concept (an AlgoMaster chapter PDF, pasted notes, or a name like "design a rate limiter", "design Uber", "consistent hashing") into a small, runnable, local Python prototype that makes the design's execution flow visible hop by hop. Covers real-time communication, social media and feeds, media streaming, location-based services, search and ranking, bookings and payments, distributed infrastructure, asynchronous processing, and standalone concept or technology chapters. Use this skill whenever the user asks to implement, prototype, build, simulate, demo, or "make real" a system design problem or concept, or drops a system design chapter into this repo, even if they never say "prototype". Not for production systems.
---

# System Design Prototype Builder

## Purpose

Build a **learning prototype**, not a product. The user has just read the theory; the prototype must let them *see* it execute. Success means: the user runs `make demo` and watches the design's core mechanism happen, with trace logs showing each hop and its latency.

Optimize for clarity of execution flow over completeness, robustness, or performance. The code is part of the lesson: the user reads it to see how each step in the chapter becomes a real call. A prototype that runs but can't be read top to bottom by someone who has only read the chapter has failed.

## Inputs

- **Chapter source**: a PDF path, pasted text, or a problem name. Read it fully, including deep dives and follow-ups, since those usually hold the most interesting mechanics. If only a name is given, ask for the chapter before designing; never design from memory alone.
- **Repo root**: `system-design/`. Each problem lives in its own folder named with a kebab-case slug (e.g., `rate-limiter/`). The Python package inside uses the snake_case slug (e.g., `rate_limiter`).

If the problem folder already exists, stop and ask whether to extend it, start over, or run a readability pass on it (see Readability pass).

## Two kinds of chapters

- **Problem chapters** ("Design X"): there are end-to-end flows. Build the components from the high-level design and drive real requests through them.
- **Concept chapters** (a must-know topic or technology deep dive such as consistent hashing, CAP, Kafka, or caching strategies): there is no product. The "flow" is the mechanism operating. Build the smallest topology that exercises it (e.g., N storage node processes plus a router for consistent hashing), and make the experiments the centerpiece.

## Workflow (gated)

Every phase ends at a **STOP**. At a STOP, report using the gate format below and wait for the user's explicit go-ahead. Never run ahead into the next phase.

If the user tells you to build everything in one go, you may skip the waiting, and nothing else: still build one flow at a time, and at each point where a STOP would be, run `make check`, do the cold read, and commit.

### Phase 1: Design map

1. Start the problem branch (see Git workflow).
2. Read `references/coding-conventions.md` and `references/archetypes.md`.
3. Classify the chapter into one or more archetypes (table below). The archetype tells you which mechanism must be visible and which experiments matter.
4. Write `<slug>/DESIGN_MAP.md` containing:
   - **Archetype(s)** and the core mechanism the prototype must make visible, in one sentence.
   - **Component table**: `Component | Chapter section | Fidelity | Implementation | Port(s)`. Fidelity is one of `real`, `substitute`, `simulated`, `skipped` (see the fidelity rule).
   - **Vocabulary**: chapter term → code name, for every component, message, and store. The code uses the chapter's words.
   - **Flows**: each core flow as numbered steps, taken from the chapter's own step list where it has one, in the order the chapter introduces them. For each step give the hop (`gateway → viewer`) and the name of the function that will implement it. This step map is the contract for the code: one step, one function. When one flow consumes data another produces, build the producer first.
   - **Data model**: tables, keys, indexes, topics, or queues, preserving the chapter's partitioning, ordering, and uniqueness semantics even when the store is substituted.
   - **Scale-down mapping**: chapter numbers → demo numbers, preserving the ratios that matter for the mechanism.
   - **Proposed experiments**: 2–4 tradeoffs from the chapter worth seeing live (the chapter's archetype in `references/archetypes.md` lists typical ones).
   - **Assumptions and out of scope**: anything ambiguous in the chapter, plus what the chapter itself scopes out.
   - **Left out on purpose**: what a production system would need that the chapter doesn't teach (see the readability rule). Keep this list; don't build it.
5. Commit.

**STOP.**

### Phase 2: Scaffold + first flow

1. Scaffold with `uv` so every dependency resolves to its latest version:
   - `uv init --package --name <slug_pkg> --python 3.13 --vcs none --no-readme <slug>`
   - `uv add` the runtime dependencies the design needs (always `fastapi`, `uvicorn`, `pydantic-settings`, `httpx`; plus store or broker clients).
   - `uv add --dev ruff pyright honcho`, and set `[tool.pyright] typeCheckingMode = "strict"` in `pyproject.toml`.
   - Copy `assets/problem-template/tracing.py` into `src/<slug_pkg>/` and `assets/problem-template/Makefile` into `<slug>/`. Set `PKG` and `HEALTH_URLS` at its top, and leave `LINE_BUDGET` alone; its pattern targets pick up `clients/demo_<flow>.py` and `experiments/<name>.py` automatically.
   - Write `Procfile` (one line per service process), `.gitignore`, and `docker-compose.yml` only if the design uses real infra.
2. Every service exposes `GET /health`. `make up-bg` must bring everything up and report all services healthy.
3. Implement the first flow from `DESIGN_MAP.md`, one function per step in its step map, with full tracing (see `references/tracing-conventions.md`).
4. Write `clients/demo_<flow>.py`: it drives the flow end to end with a forced-sampled trace (`new_trace(sampled=True)`), then calls `print_trace` on it. `make demo-<flow>` runs it.
5. Run `make up-bg`, then `make demo-<flow>`. Confirm the trace shows every hop. Run `make down`.
6. Run `make check`, do the cold read (see the readability rule), then commit.

**STOP.**

### Phase 3: Remaining flows

One flow per iteration, same steps 3–6 as above. Append each finished flow to `DEMO_FLOWS` in the Makefile so `make demo` runs them all in order.

**STOP after each flow.**

### Phase 4: Experiments

Implement the approved experiments as `experiments/<name>.py`. Each is toggled by an environment variable or CLI flag and prints a before/after comparison of whatever metric the tradeoff is about (latency, throughput, message count, error rate, rebalance cost, recovery time). Both sides of a comparison use the same random seed and identical load, and results print as one table. `make exp-<name>` runs each one. Run them all, run `make check`, do the cold read, then commit.

**STOP.**

### Phase 5: LEARN.md

Write `<slug>/LEARN.md`, a "run this, watch this" walkthrough. For each step, give the command, what to look for in the output, and the chapter section it demonstrates. End with "Things to try": small edits the user can make to break or stress the design. Commit.

**STOP.** Summarize the finished prototype and ask whether to merge `sd/<slug>` into `main`. Merge only after an explicit yes (see Git workflow).

## Gate report format

At every STOP, report in this shape and nothing longer:

- **Built**: files added or changed, one line each.
- **Run**: exact commands.
- **Trace excerpt**: 5–15 real lines from your own run (never invented).
- **Concept shown**: which chapter idea this makes visible, in one or two sentences.
- **Read first**: the files to open, in reading order, and the one function to start from.
- **Commit**: short hash and message on `sd/<slug>`.
- **Next**: the proposed next step, as a question.

## Archetypes

Use this table to decide what must be real and visible. Detailed guidance and a worked design map per archetype are in `references/archetypes.md`.

| Archetype | Typical chapters | Mechanism that must be visible | Usually real |
|---|---|---|---|
| Real-time communication | chat, live comments, notifications, collaborative editing | persistent connections, pub/sub fanout, ordering, reconnect | broker, connection gateway replicas |
| Social media and feeds | news feed, timelines, likes, follows | fanout-on-write vs fanout-on-read, cache hydration | cache, feed workers |
| Media streaming and delivery | video upload, streaming, CDN | chunked upload, processing pipeline, edge caching | pipeline workers, cache proxy |
| Location-based services | ride matching, nearby search, delivery tracking | geospatial indexing, high-rate location updates | geo index (e.g., Redis GEO) |
| Search and ranking | typeahead, search engine, top-K | index build vs query path, ranking, index freshness | index service |
| Bookings and payments | ticket booking, payments, inventory | contention, locking, idempotency, transactions | a database with real transactions and row locks |
| Distributed infrastructure | rate limiter, KV store, ID generator, distributed cache | partitioning, replication, coordination, shared state | multiple node processes, shared store |
| Asynchronous processing | job scheduler, web crawler, email pipeline | queues, worker pools, retries, backpressure, dead letters | queue, worker replicas |

A chapter can span several archetypes; list all that apply and take the union of their visible mechanisms.

## Rules

### Readability (the first rule)

When this rule conflicts with completeness or robustness, readability wins. Details and examples are in `references/coding-conventions.md`.

- **One step, one function.** Each step in the `DESIGN_MAP.md` step map is one function in the service's `app.py`, named verb-plus-object in the chapter's vocabulary (`subscribe_gateway_to_topic`, never `attach`). The endpoint or consumer loop only calls the step functions in order.
- **One-line docstring per step.** `app.py` opens with a module docstring listing the flow's steps and their functions. Every function in it has a one-line docstring naming its flow and step. No comments inside function bodies.
- **Happy path only.** Build the mechanism the chapter teaches and nothing around it: no cursor encoding, pagination tokens, de-duplication, locks, stats endpoints, retries, or recovery unless the chapter teaches them. A failure case appears only as an experiment. List what you skipped under "Left out on purpose".
- **Plain Python.** One idea per line: no nested conditional expressions, tuple assignments, dense comprehensions, or logic in lambdas.
- **Flow apart from plumbing.** `app.py` holds only the flow. `lifespan`, clients, and dependencies go in `wiring.py`; infrastructure calls and typing workarounds go in thin adapter modules.
- **Budgets**, enforced by `make check`: 25 lines per function body, 150 lines per file, 2 levels of control-flow nesting, and `LINE_BUDGET` (600) lines for the package excluding `tracing.py`. When a budget is exceeded, split by chapter step or cut scope. Never raise `LINE_BUDGET` or weaken the checker yourself; if a budget truly can't be met, say why at the STOP and let the user decide.
- **Cold read before every STOP.** Reread each file you changed as someone who has read the chapter and nothing else. For every function, you must be able to name the chapter step it implements; for every name, the chapter term it comes from. Anything that fails is rewritten or removed before you report.

### Fidelity rule

A component runs as **real** infrastructure only when the chapter's concept depends on that component's behavior (e.g., a broker when the lesson is fanout, a transactional database when the lesson is double-booking). Otherwise use a **substitute** that preserves the access pattern (e.g., a wide-column store → SQLite with a composite index matching its partition and clustering keys). Use **simulated** for things that can't run locally in a meaningful way (e.g., geo regions → separate process groups with injected latency; a CDN → a caching proxy process). Use **skipped** for out-of-scope items. Typical choices per archetype are in `references/archetypes.md`; justify any deviation in `DESIGN_MAP.md`.

### Process topology

- One service = one OS process with its own port. Hops between services must be real network calls (HTTP, SSE, WebSocket, broker, queue), never in-process function calls.
- Replicas are separate Procfile entries with an `INSTANCE_ID` env var (e.g., `worker_1`, `worker_2`) so the user can kill one and watch the system react.
- Port convention: `8000` for the entry service, then a block of 100 per service type (`8100+`, `8200+`, …), with replicas numbered within the block. Record all ports in `DESIGN_MAP.md`.

### Tracing

Every hop logs through the problem's `tracing.py` with a propagated trace ID. No hop may be silent. Follow `references/tracing-conventions.md` exactly; consistent log shape across problems is what makes prototypes comparable.

### Scope discipline

- The package stays within `LINE_BUDGET`. If a flow can't fit, propose cutting scope at the next STOP instead of writing it.
- No auth, TLS, retries, or rate limiting unless the chapter's concept is about that mechanism.
- No ORMs, frameworks, or abstractions the chapter doesn't call for. Plain, readable code beats clever code here.
- Clients (load generators, simulated users or devices, and a minimal browser page when the design involves browser APIs) live in `clients/`.

### Stack and API currency

- Python 3.13, `uv`, FastAPI with `lifespan` (never `on_event`), Pydantic v2, `uvicorn`, `httpx` (async) for clients, `honcho` for the Procfile.
- Use the store or broker the fidelity rule calls for, through its current async client (e.g., `redis.asyncio`, never `aioredis`; `aiosqlite`; `asyncpg` or `psycopg` 3 for Postgres).
- Before using any library feature, check the installed version (`uv pip show <pkg>`) and use its current API. For SSE, use FastAPI's native support if the installed version provides it; otherwise use `sse-starlette`.
- Follow `references/coding-conventions.md` for all code.

### Honesty

- Never claim a flow works without running it. Trace excerpts in gate reports must come from real runs.
- If something in the chapter is ambiguous or seems wrong, say so in `DESIGN_MAP.md` under assumptions rather than silently picking an interpretation.
- Always leave the environment clean: `make down` after verification.

## Git workflow

The user pushes to GitHub themselves. The agent works only with the local repository.

- **Start**: run `git status`. If the repo isn't a git repository, or has uncommitted changes outside `<slug>/`, stop and ask. Otherwise run `git switch -c sd/<slug> main`. If `sd/<slug>` already exists, stop and ask whether to continue on it or start over.
- **Commit at every STOP**, only after the phase's verification and `make check` pass. Never commit a broken state.
- **Stage only the problem folder**: `git add -- <slug>/`. Never `git add -A`, `git add .`, or paths outside `<slug>/`.
- **Messages** follow Conventional Commits, `<type>(<slug>): <summary>`, with the chapter sections covered in the body:

  ```
  feat(rate-limiter): phase 2 scaffold + token bucket flow

  Chapter sections: 3.1, 4.2
  ```

  Types: `feat` for new flows and experiments, `docs` for `DESIGN_MAP.md` and `LEARN.md`, `fix` for corrections after a STOP, `refactor`, `chore`.
- **Changes requested at a STOP** become new commits. Never amend, rebase, reset, or otherwise rewrite committed history.
- **Merge after Phase 5**, only on an explicit yes: `git switch main`, then `git merge --no-ff sd/<slug> -m "feat(<slug>): complete prototype"`. `--no-ff` keeps the phase-by-phase history visible on `main`. If the merge conflicts, stop and report; never resolve by discarding either side. Leave the branch in place unless the user asks to delete it.
- **Never** push, pull, fetch, add or change remotes, force anything, or touch other branches.
- `.gitignore` contains exactly `.venv/`, `__pycache__/`, `logs/`, and `*.db`.

## Readability pass

Use this on a prototype that already runs but is hard to read. It changes structure and names, never behavior the demos show.

1. Work on the problem's existing `sd/<slug>` branch (create it from `main` if it's gone). Run `make up-bg` and every demo first, and keep the trace output as the baseline.
2. Add the step map and vocabulary to `DESIGN_MAP.md` if they're missing, and list under "Left out on purpose" everything the code does that the chapter doesn't teach. **STOP** for approval of that list.
3. Replace the `check` target in the problem's Makefile with the template's, and run `make check` to get the findings.
4. One service at a time: delete what was approved for removal, move plumbing to `wiring.py`, split the flow into step functions with docstrings, and rename to the chapter's vocabulary. After each service, rerun the demos; the traces must show the same hops as the baseline. Commit as `refactor(<slug>): ...`.
5. Update `LEARN.md` where names or files changed. **STOP** with the gate report.

## Output layout per problem

```
<slug>/
├── .gitignore
├── DESIGN_MAP.md
├── LEARN.md
├── Makefile
├── docker-compose.yml        (only if real infra is used)
├── Procfile
├── pyproject.toml
├── src/<slug_pkg>/
│   ├── tracing.py                (the template, unchanged)
│   ├── models.py                 (payloads that cross a network boundary)
│   ├── settings.py
│   ├── wiring.py                 (lifespan, clients, dependencies)
│   ├── <store>.py, broker.py     (thin adapters, only those the design needs)
│   └── <service_name>/app.py     (the flow: endpoints and step functions)
├── clients/
└── experiments/
```
