---
title: Pastebin
tags: [hld, case-study, extras, read-heavy, object-storage, expiry]
difficulty: easy
last_revised:
---

# Pastebin

![[diagram-pastebin.excalidraw]]

> [!summary] 30-second answer
> Text goes to cheap object storage, and a small record (key, expiry, rights) into a key-value database, in that order. The key is random, because texts can be private. Reads go through a CDN and a cache, and every read checks the expiry itself. "Burn after reading" is one conditional update, so only one reader can win.

## Scope

| In | Out | Quality targets |
|---|---|---|
| Save, open, expiry, private, burn after reading | Editing together, teams, colouring | <200 ms, 99.9% up, never lost, hard to guess |

## Numbers

| What | Working | Result |
|---|---|---|
| New texts | 5M a day | ~60/s |
| Reads | 50M a day, peak 3× | ~1,700/s |
| Text | 5M × 10 KB | 50 GB/day, ~18 TB/year |

## API and data

- `POST /pastes` → link and a secret delete key
- `GET /pastes/{key}` → text, `404` or `410`
- Record: key, place of the text, size, language, `expires_at`, burn, hash of the delete key
- Very short texts (<1 KB) can stay in the record and save one step

## The two paths

**Save:** limits → random key → text to S3 → record.

**Read:** CDN (public only) → record: expired, allowed? → cache → S3.

## Decisions to defend

| Choice | Over | Because |
|---|---|---|
| Text apart from the record | All in one database | Large rows slow down the database and its backups |
| Random key of 8 characters | Counter | 62⁸ = 218 trillion possibilities, nobody finds others by trying |
| Text first | Record first | An orphan text is harmless, a dead link isn't |
| Large files directly to S3 | Through our service | Less traffic for us |

## Deep dive 1: expiry

- Reading checks `expires_at`. That alone makes it correct.
- Deleting is only housekeeping: automatic expiry in the database, lifecycle rules in S3.
- Time in cache and CDN = the smaller of default and remaining life.

## Deep dive 2: burn after reading

```sql
UPDATE pastes SET burned = true WHERE key = :key AND burned = false;
```

- One row changed: show the text. Zero: `410`.
- Chat apps fetch links for a preview and would burn it. So show a button first and read only on a click.
- Never through a CDN, with `Cache-Control: no-store`.
- Page crashed after the claim? The text is lost to the reader. That is the price of the promise.

## Compared with a URL shortener

| | URL shortener | Pastebin |
|---|---|---|
| Stored | ~100 bytes | ~10 KB |
| Answer | Redirect | The content |
| Key | Counter, scrambled | Random |

## What if it breaks?

| Failure | What happens |
|---|---|
| Storage slow | Popular texts from cache and CDN |
| Crash in the middle of saving | Text without a record, removed later |
| Key already exists | Conditional insert fails, take a new key |

## Depth by level

- **Mid:** text and record apart, key, cache.
- **Senior:** expiry on every layer, burn, order of writing.
- **Staff:** abuse, encryption in the browser, storage cost.

## Test yourself

> [!question]- How could you promise that you can't read the text yourself?
> Encrypt in the browser and put the key after `#` in the link. Browsers don't send that part to the server.

> [!question]- Same text saved twice: store once?
> Possible by hash, but it saves little and makes deleting harder.

> [!question]- Why keep the record after burning?
> To answer "was read" instead of "never existed".

> [!question]- Is a random key enough for private texts?
> It is as good as the link stays secret. For more, add a password or login.

> [!question]- How do you delete without an account?
> With the secret delete key from saving. We store only its hash.
