# Maintainer Workflow

Internal guide for developing, organizing, and publishing topics cleanly to this showcase repository.

---

## 1. Branching Model

All published, showcase-ready work lives on **`main`** across three top-level directories so GitHub displays accurate language stats, contribution activity, and clean browsing:

```text
main
├── low-level-design/
├── high-level-design/
└── concurrency/
```

Use the three track branches (or per-topic branches) for work-in-progress, then merge into `main` once a topic is polished:

```bash
# Work on a track branch (or a topic branch like lld/parking-lot)
git checkout lld
# ... build notes, diagrams, code, and tests ...

# Merge finished work into main (via PR on GitHub or local merge)
git checkout main
git merge --no-ff lld -m "feat(lld): add <topic-name>"
```

- **Publish only polished work to `main`:** Avoid pushing empty placeholder directories or half-finished drafts to `main`.
- **Keep track branches synced after merging:** `git checkout lld && git merge main` (or delete short-lived `lld/<topic>` branches after PR merge).
- **Previous work archive:** Earlier HLD prototypes, Excalidraw boards, and legacy tooling are preserved on the `archive/v1` branch.

---

## 2. Progressive Topic Layout

Every topic follows the same self-contained structure — start with a crisp `README.md`, and add optional folders as you build code or references:

```text
<track>/<category>/<topic-slug>/
├── README.md       # Required: diagram, trade-offs, quickstart, observed output, references
├── references/     # Optional: lightweight .excalidraw boards, papers, cheatsheets
├── src/            # Optional: runnable implementation
├── tests/          # Optional: unit tests, stress/race tests, benchmarks
└── Makefile        # Optional: standard `make run` and `make test` entry points
```

### Starting a New Topic

Copy the matching showcase template from `.github/templates/`:

- LLD: `.github/templates/lld.md`
- HLD: `.github/templates/hld.md`
- Concurrency: `.github/templates/concurrency.md`

When the topic is ready to publish:
1. Add it to the track's index table (`<track>/README.md`).
2. If it is a flagship project, feature it in the root `README.md` **Featured Highlights** table.

---

## 3. Commit Conventions

| Prefix | When to use | Example |
|---|---|---|
| `feat(<topic>):` | New runnable project or major capability | `feat(parking-lot): add multi-floor spot allocation strategy` |
| `docs(<topic>):` | Architecture write-up, diagrams, trade-offs | `docs(consistent-hashing): add virtual-node rebalance analysis` |
| `test(<topic>):` | Unit tests, race checks, stress/load benchmarks | `test(blocking-queue): add 16-thread contention stress test` |
| `ref(<topic>):` | Curated references or Excalidraw diagrams | `ref(rate-limiter): add token-bucket sequence diagram` |
| `chore:` | Repo index updates, templates, hygiene | `chore: feature parking-lot in root README` |

---

## 4. Storage & Repo Hygiene

- Virtual environments (`.venv/`, `venv/`), caches (`__pycache__/`, `.ruff_cache/`, `.pytest_cache/`), build outputs, runtime logs (`logs/`), and local SQLite files (`*.db`) are ignored in `.gitignore`.
- Avoid committing multi-megabyte raw binaries or PDFs — prefer Mermaid diagrams, lightweight `.excalidraw` files, or external links.
- To reclaim local disk space from ignored caches/venvs at any time:
  ```bash
  git clean -ndX   # preview what will be removed
  git clean -fdX   # delete ignored local artifacts
  ```
