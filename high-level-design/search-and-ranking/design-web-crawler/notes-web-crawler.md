---
title: Web Crawler
tags: [hld, case-study, crawling, queues, bloom-filter, politeness]
difficulty: medium
last_revised:
---

# Web Crawler

![[diagram-web-crawler.excalidraw]]

> [!summary] 30-second answer
> A crawler is a loop: take a link, fetch the page, store it, find links, add the new ones. The heart is the queue system. Front queues decide what is important, back queues hold one website each, and a clock says when each site may be visited again. A Bloom filter remembers seen links, and a content fingerprint catches the same page under different addresses.

## Scope

| In | Out | Quality targets |
|---|---|---|
| Fetch, store, find links, revisit | Search, logins, media | Polite, 1B pages/month, survives bad pages, no repeats |

## Numbers

| What | Working | Result |
|---|---|---|
| Speed | 1B ÷ 30 days | ~390 pages/s |
| Download | 390 × 500 KB | ~200 MB/s |
| Storage | 1B × 500 KB | 500 TB/month, far less compressed |
| Bloom filter | 10B links × 9.6 bits (1% wrong) | 12 GB |

390 pages a second is not much for the machines. **The limit is about one request a second per website**, so you must work on thousands of sites at once.

## Data

- **Link:** hash, site, priority, last and next visit, status, tries
- **Page:** link hash, time, content hash, file path in S3
- **Site:** robots.txt rules, delay, DNS answer, error count

Many small pages are packed into large files, because billions of tiny objects are slow and expensive.

## One trip around the loop

1. Choose the site whose waiting time ended first, take its next link.
2. Check robots.txt (cached), then fetch with a time and size limit.
3. Store the page if its fingerprint is new.
4. Clean each found link, ask the filter, add new ones to the front queues.

## Decisions to defend

| Choice | Over | Because |
|---|---|---|
| Front + back queues | One queue | Importance and politeness are different questions |
| Each site belongs to one machine | Any machine fetches | No shared counter needed to keep the pace |
| Bloom filter + database | Database only | Most found links are already known |
| Breadth first with priorities | Depth first | Good pages are near the start |

## Deep dive 1: being polite

- Follow robots.txt, identify yourself, and keep a delay per site. If a site gets slower, wait longer.
- `429` or `503`: back off, and respect `Retry-After`.
- Limit by server address too. A thousand small sites may share one machine.
- Use consistent hashing for site → machine, so adding machines moves few sites.

## Deep dive 2: the same thing twice

| Problem | Fix |
|---|---|
| Same address written differently | Clean it: lowercase host, drop `#part`, sort parameters, drop tracking ones |
| Same content, other address | Hash of the text |
| Almost the same content | SimHash: similar pages get similar fingerprints |

## Deep dive 3: coming back

- Learn how often each page changes. Changed: come back sooner. Unchanged: later.
- Ask with `If-Modified-Since` or `ETag`. A `304` costs almost nothing.
- Split capacity, for example 70% known pages and 30% new ones.

## Traps and heavy pages

- Endless calendars and generated links: limit depth, pages per site and link length.
- Pages built by JavaScript need a real browser, many times slower. Use it only when the plain page is nearly empty.

## What if it breaks?

| Failure | What happens |
|---|---|
| Machine | Links it borrowed return to the queue after a time limit |
| Filter lost | Reload a saved copy, plus links added since |
| Bad page crashes the parser | Separate process, mark the link, go on |
| Whole site down | Longer and longer waits, then only a weekly check |

## Depth by level

- **Mid:** the loop, queue, seen check, storage.
- **Senior:** politeness by design, Bloom filter size, near copies, revisits.
- **Staff:** cost per useful page, many regions, spam, legal limits.

## Test yourself

> [!question]- Why isn't one priority queue enough?
> The top could be 10,000 links of the same site. You would either hammer it or stand still.

> [!question]- What does a mistake of the Bloom filter mean?
> It says "seen" for a new link, so that page is skipped. It never says "new" for a seen one.

> [!question]- When is a link marked as done?
> After the page is stored. Before that it is only borrowed, so a crash loses nothing.

> [!question]- How do you split work over 50 machines?
> By hash of the site, not of the link. Then one machine controls each site's pace.

> [!question]- Would you use Kafka as the queue?
> For passing pages between steps, yes. For choosing the next site by time, no: it reads in order and can't pick.
