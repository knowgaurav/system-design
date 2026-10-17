# Design Multithreaded Web Crawler

> **Track** Concurrency · **Stack** Java 25 · **Key concepts** Completion service · Host quotas

Discover absolute URLs once per crawl. Bound total discoveries, workers and simultaneous fetches per host. A supplied fetcher keeps examples offline.

← [Back to Concurrency](../../README.md)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

## Interview Revision

**Walkthrough**  A links to B twice and B points back to A. The coordinator marks each URL at discovery and waits for outstanding work even when the pending deque empties.

**Trace the demo** · [WebCrawlerDemo](./src/main/java/com/systemdesign/concurrency/webcrawler/WebCrawlerDemo.java) · [Verified output](#verified-output)

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **When is normal termination safe?** | Both the frontier and in-flight count must be empty. An active worker can still discover links. |
| **Why rotate a busy host?** | Blocking a worker on that host can leave other domains idle. A scan can schedule another host immediately. |

## Design Overview

```mermaid
flowchart TD
    N0["Deduplicate seeds"] --> N1["Check host quota"] --> N2["Dispatch fetch"] --> N3["Collect completion"] --> N4["Discover links"]
    N4 -->|More work| N1
    N1 -->|Host busy| W["Rotate pending URL"] --> N1
```

## Complexity Analysis

O(e + v²) worst-case scheduling for v pages and e links, O(v) bookkeeping plus active link lists.

## Project Layout

Main and test sources share the package `com.systemdesign.concurrency.webcrawler`. Open the file links to follow the implementation.

| Root | Source | Responsibility |
|---|---|---|
| main | [PageFetcher.java](./src/main/java/com/systemdesign/concurrency/webcrawler/PageFetcher.java) | Supply links for an offline or network-backed page |
| main | [WebCrawler.java](./src/main/java/com/systemdesign/concurrency/webcrawler/WebCrawler.java) | Coordinate the frontier, URL claims and per-host quotas |
| main | [WebCrawlerDemo.java](./src/main/java/com/systemdesign/concurrency/webcrawler/WebCrawlerDemo.java) | Run the Design Multithreaded Web Crawler example |
| test | [WebCrawlerTest.java](./src/test/java/com/systemdesign/concurrency/webcrawler/WebCrawlerTest.java) | Exercise the cases listed under Test Coverage |

## Quickstart

Run from this problem directory with JDK 25. Compilation uses a temporary output directory.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -Xlint:all -Werror -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.concurrency.webcrawler.WebCrawlerTest
java -cp "$classes" com.systemdesign.concurrency.webcrawler.WebCrawlerDemo
```

### Verified Output

```text
Passed 2 checks for WebCrawler
[https://example.test/, https://example.test/one, https://example.test/two]
```

## Concurrency and Thread Safety

One coordinator owns the frontier and host counts. Workers return links through completed futures. A stop request ends admission as the coordinator observes it and drains in-flight fetches.

<details>
<summary>Review the implementation of WebCrawler.crawl</summary>

```java
public Set<URI> crawl(List<URI> seeds, PageFetcher fetch) throws InterruptedException, ExecutionException {
    var seen = new HashSet<URI>();
    var done = new HashSet<URI>();
    var pending = new ArrayDeque<URI>();
    var active = new HashMap<String, Integer>();
    discover(seeds, seen, pending);
    try (var pool = Executors.newFixedThreadPool(workers)) {
        var results = new ExecutorCompletionService<Page>(pool);
        int running = 0;
        while (!pending.isEmpty() || running > 0) {
            int candidates = pending.size();
            while (!stopped && running < workers && candidates-- > 0) {
                URI url = pending.removeFirst();
                String host = host(url);
                if (active.getOrDefault(host, 0) >= perHost) {
                    pending.addLast(url);
                    continue;
                }
                active.merge(host, 1, Integer::sum);
                results.submit(() -> new Page(url, List.copyOf(fetch.links(url))));
                running++;
            }
            if (running == 0) break;
            Page page = results.take().get();
            running--;
            active.merge(host(page.url()), -1, Integer::sum);
            done.add(page.url());
            if (!stopped) discover(page.links(), seen, pending);
        }
    }
    return Set.copyOf(done);
}
```

</details>

## Extensions

Group pending work by host to avoid rescans. Define URL normalization and retry policy before real I/O. Here a fetch failure aborts the run and the pool waits for active calls.

## Test Coverage

- [x] `cyclesAndHostLimit()` — Two hosts overlap while requests to one host serialize. Duplicate links never trigger another fetch.
- [x] `stopDrainsActiveWork()` — A stop issued during fetch retains its result and suppresses discovered work.
