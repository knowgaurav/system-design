# System Design & Concurrency Learning Repository

A personal knowledge base and hands-on lab for **Low-Level Design (LLD)**, **High-Level Design (HLD)**, and **Concurrency**. Every topic starts lightweight with notes and curated references, and grows into a small runnable project when useful.

---

## 1. Branch Architecture

This repository uses a **thin `main` hub** paired with **three long-lived learning track branches**, plus an archive of earlier work:

| Branch | Role | Contents |
|---|---|---|
| [`main`](https://github.com/knowgaurav/system-design/tree/main) | **Repo Hub** | This guide, `.gitignore`, topic templates (`templates/`), and helper scripts (`scripts/`) |
| [`lld`](https://github.com/knowgaurav/system-design/tree/lld) | **Low-Level Design** | OOP, SOLID, design patterns, class diagrams, and machine-coding projects |
| [`hld`](https://github.com/knowgaurav/system-design/tree/hld) | **High-Level Design** | Distributed systems building blocks, architecture notes, and system case studies |
| [`concurrency`](https://github.com/knowgaurav/system-design/tree/concurrency) | **Concurrency** | Synchronization primitives, concurrency patterns, classic problems, and race/stress demos |
| [`archive/v1`](https://github.com/knowgaurav/system-design/tree/archive/v1) | **Archive (Read-Only)** | Snapshot of earlier HLD prototypes, Excalidraw boards, and legacy tooling |

### Branch Rules

1. **Keep `main` lightweight:** Only repo-wide documentation, `.gitignore`, `templates/`, and `scripts/` live on `main`. Never commit topic notes or projects directly to `main`.
2. **Never merge track branches back into `main`:** `lld`, `hld`, and `concurrency` stay permanently separate so each branch has a focused, clutter-free workspace.
3. **Sync shared updates downward (`main` → tracks):** When templates, scripts, or `.gitignore` change on `main`, pull them into a track branch with:
   ```bash
   git checkout lld   # or hld / concurrency
   git merge main
   ```
4. **Optional parallel checkouts (`git worktree`):** If you study multiple tracks in the same week and want to avoid branch-switching churn in your editor, check them out side-by-side:
   ```bash
   git worktree add ../system-design-lld lld
   git worktree add ../system-design-hld hld
   git worktree add ../system-design-concurrency concurrency
   ```

---

## 2. Progressive Topic Structure

Every topic across all three branches follows the same folder layout. Start with just a `README.md`, and add optional folders only as the topic grows:

```text
<category>/
  <topic-slug>/
    README.md       # Required: concept notes, diagrams, trade-offs, references
    references/     # Optional: Excalidraw boards, cheatsheets, papers, screenshots
    src/            # Optional: short runnable implementation / prototype
    tests/          # Optional: unit tests, edge-case checks, race/stress tests
    Makefile        # Optional: standard `make run` and `make test` commands
```

---

## 3. Track Categories & Focus Areas

### `lld` — Low-Level Design
- `01-fundamentals/` — OOP principles, SOLID, composition vs. inheritance, clean interfaces
- `02-design-patterns/` — Creational, Structural, and Behavioral patterns
- `03-machine-coding/` — Full LLD problems (Parking Lot, LRU Cache, Splitwise, Elevator, Rate Limiter, etc.)
- **Focus:** Requirements & scope, entities & interfaces, UML/class diagrams (Mermaid or Excalidraw), extensibility trade-offs, and unit tests.

### `hld` — High-Level Design
- `01-building-blocks/` — Caching, consistent hashing, sharding, replication, queues, rate limiting, consensus, load balancing
- `02-case-studies/` — End-to-end systems (URL Shortener, Chat, News Feed, Drive, YouTube, Notification System, etc.)
- **Focus:** Functional & non-functional requirements, back-of-the-envelope estimates, API & data model, architecture diagram, failure modes/trade-offs, and optional small prototypes.

### `concurrency` — Concurrency & Multithreading
- `01-primitives/` — Threads, mutexes, semaphores, condition variables, atomics, memory models, async/event loops
- `02-patterns/` — Producer-Consumer, Thread Pool, Reader-Writer, Actor, Fan-out/Fan-in, Structured Concurrency
- `03-problems/` — Bounded Blocking Queue, Dining Philosophers, Token Bucket, Web Crawler, Lock-Free Structures
- **Focus:** Shared state & invariants, failure modes (race conditions, deadlocks, livelocks, starvation), and runnable broken-vs-fixed or stress-tested demos.

---

## 4. Workflow: Adding a Topic

Each track branch maintains a top-level `README.md` with a **Learning Tracker** table (`📝 Notes`, `🔨 Project`, `✅ Reviewed`).

Use the branch-aware scaffolding script from any track branch (`lld`, `hld`, or `concurrency`):

```bash
# 1. Switch to the target track branch
git checkout lld

# 2. Scaffold a notes-only topic
./scripts/new-topic.sh 02-design-patterns strategy

# 3. Or scaffold a topic with runnable project & references folders
./scripts/new-topic.sh 03-machine-coding parking-lot --code --refs
```

The script automatically detects your current branch, applies the matching template from `templates/`, and creates the folder structure.

---

## 5. Commit Conventions

Use short, scannable prefixes so branch history doubles as a study log:

| Prefix | When to use | Example |
|---|---|---|
| `notes(<topic>):` | Concept explanations, diagrams, summaries | `notes(consistent-hashing): add virtual nodes trade-offs` |
| `ref(<topic>):` | Links, papers, Excalidraw diagrams, cheatsheets | `ref(parking-lot): add class diagram board` |
| `proj(<topic>):` | Short runnable code or prototype | `proj(blocking-queue): implement bounded queue with condvar` |
| `test(<topic>):` | Unit tests, benchmarks, race/stress tests | `test(blocking-queue): add 16-thread contention test` |
| `chore:` | Templates, scripts, index README updates, repo hygiene | `chore: update lld learning tracker` |

---

## 6. Storage & Repo Hygiene

- **Keep local artifacts out of Git:** Virtual environments (`.venv/`, `venv/`), build outputs, caches (`__pycache__/`, `.ruff_cache/`, `.pytest_cache/`, `target/`, `node_modules/`), runtime logs (`logs/`), and generated SQLite files (`*.db`) are ignored globally in `.gitignore`.
- **Avoid large raw binaries:** Prefer Markdown + Mermaid diagrams, lightweight `.excalidraw` files, or external links over committing large multi-megabyte PDFs or datasets.
- **Reclaim local disk space anytime:** Run `git clean -fdX` (preview first with `git clean -ndX`) to wipe ignored caches, venvs, and local DBs across a checkout.
