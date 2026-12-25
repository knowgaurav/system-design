---
name: commit-and-push
description: >-
  Verifies, commits, and pushes newly added or updated system-design topics
  following this repository's Java 25 layout, track README indexes, and
  conventional commit workflow. Use whenever the user asks to commit, push,
  or publish a newly added LLD, HLD, or Concurrency problem.
---

# Commit and Push Topic

Follow this workflow to safely verify, commit, and push a problem addition or update in this repository without leaving broken builds, stale links, or stray artifacts behind.

## 1. Inspect Changes & Identify Scope

Run `git status -s` and `git branch --show-current`.

- Identify the affected track (`low-level-design/`, `high-level-design/`, or `concurrency/`) and `<topic-slug>` folder.
- Confirm no stray binaries, `.DS_Store`, `out/`, `*.class`, or local secrets appear as untracked/staged files.

## 2. Verify Java Build & Tests

For every touched Java topic under `<track>/<category>/<topic-slug>/`:

1. Compile main and test sources cleanly with JDK 25:
   ```bash
   cd <topic-dir> && rm -rf out && \
   javac -Xlint:all -Werror -d out \
     $(find src -name '*.java')
   ```
2. Run each `*Test` class (and `Main` if present) via `java -cp out <fqcn>`.
3. Clean up `out/` immediately after verification:
   ```bash
   rm -rf out
   ```
4. If compilation or any test fails, stop and fix the failure before committing.

## 3. Check Documentation & Track Index

- Confirm `<topic-dir>/README.md` exists and its folder paths / quickstart commands match the actual `<topic-slug>`.
- Confirm the topic is listed in its track index (`<track>/README.md`) with a valid relative link.
- If the user asked to feature the project, also update the **Featured Highlights** table in root `README.md`.

## 4. Stage & Commit (Conventional Format)

Stage only intended paths explicitly (avoid blind `git add -A`):

```bash
git add <topic-dir> <track>/README.md
```

Use the commit prefix conventions from `.github/WORKFLOW.md`:

| Prefix | When to use |
|---|---|
| `feat(<topic-slug>):` | New runnable Java topic or major capability |
| `docs(<topic-slug>):` | Write-up, diagrams, or trade-offs only |
| `test(<topic-slug>):` | Tests or stress benchmarks only |
| `ref(<topic-slug>):` | References or `.excalidraw` boards |
| `chore:` | Repo indexes, skills, templates, hygiene |

Example:
```bash
git commit -m "feat(design-lru-cache): add O(1) thread-safe LRU cache with tests"
```

## 5. Push & Confirm Sync

- Push the current branch (never force-push unless the user explicitly asks):
  ```bash
  git push -u origin "$(git branch --show-current)"
  ```
- If working on a track branch (`lld`, `hld`, `concurrency`) or topic branch (`lld/<topic>`) and the user wants it published to `main`:
  ```bash
  git checkout main && \
  git merge --no-ff <branch> -m "feat(<track>): add <topic-slug>" && \
  git push origin main
  ```
- Verify final state:
  ```bash
  git status -sb && git log -n 2 --oneline
  ```
- Report the commit SHA, pushed branch, test pass summary, and files committed.
