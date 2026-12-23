# Design URL Shortener

> **Track** Low-Level Design · **Stack** Java 25 · **Key Concepts** `Key generation`, `Repository`, `Collision handling`, `Observer`

`URLShortenerService` delegates key creation to `KeyGenerationStrategy`. `URLRepository` maps the key to a `ShortenedURL` and supports reverse lookup. `AnalyticsService` receives events through `Observer`.

← [Back to Low-Level Design](../../README.md) · [AlgoMaster · 3.3 Full Class Diagram](https://algomaster.io/learn/low-level-design/design-url-shortener#3-3-full-class-diagram)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

---

## Interview Revision

**Walkthrough**  A customer has claimed a custom alias. The generator later produces that same key. Preserve the existing mapping and try another key for the new URL.

**Trace the demo** · [URLShortenerDemo](./src/main/java/com/systemdesign/lld/urlshortener/URLShortenerDemo.java)

Resolve the same short key twice. The destination stays the same while the analytics observer records a second visit.

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **How does Base62 differ from random generation?** | Encoding distinct numeric IDs gives distinct keys. Random candidates can collide. All strategies still share the namespace with custom aliases. |
| **Why is a separate existence check insufficient?** | Two writers can both observe an unused key. Claim it atomically when saving the mapping, then retry or reject the losing request. |
| **When should a click count?** | Resolve the key and verify that it has not expired. Only a successful resolution should produce the corresponding analytics event. |
| **What if a chosen alias already exists?** | Reject the conflicting request without changing the original destination. Automatic key generation can try another candidate, but a caller-selected alias has explicit meaning. |

---

## Design Overview

The diagram follows the course model. The [project layout](#project-layout) maps it to Java files.

```mermaid
classDiagram
    direction TB
    class EventType {
        <<enumeration>>
        URL_CREATED
        URL_ACCESSED
    }

    class ShortenedURL {
        -String longURL
        -String shortKey
        -LocalDateTime creationDate
    }

    class URLRepository {
        <<interface>>
        +save(ShortenedURL url)
        +findByKey(String key) Optional~ShortenedURL~
        +findKeyByLongURL(String longURL) Optional~String~
        +getNextId() long
        +existsByKey(String key) boolean
    }

    class InMemoryURLRepository {
        -Map~String, ShortenedURL~ keyToUrlMap
        -Map~String, String~ longUrlToKeyMap
        -AtomicLong idCounter
    }

    class Observer {
        <<interface>>
        +update(EventType type, ShortenedURL url)
    }

    class AnalyticsService {
        -Map~String, AtomicLong~ clickCounts
        +update(EventType type, ShortenedURL url)
    }

    class KeyGenerationStrategy {
        <<interface>>
        +generateKey(long id) String
    }

    class RandomStrategy {
        +generateKey(long id) String
    }

    class UUIDStrategy {
        +generateKey(long id) String
    }

    class Base62Strategy {
        +generateKey(long id) String
    }

    class URLShortenerService {
        -URLShortenerService INSTANCE
        -URLRepository urlRepository
        -KeyGenerationStrategy keyGenerationStrategy
        -String domain
        -List~Observer~ observers
        +getInstance() URLShortenerService
        +configure(String domain, URLRepository repository, KeyGenerationStrategy strategy)
        +shorten(String longURL) String
        +resolve(String shortURL) Optional~String~
        +addObserver(Observer observer)
        +removeObserver(Observer observer)
        +notifyObservers(EventType type, ShortenedURL url)
    }

    URLRepository <|.. InMemoryURLRepository
    Observer <|.. AnalyticsService
    KeyGenerationStrategy <|.. RandomStrategy
    KeyGenerationStrategy <|.. UUIDStrategy
    KeyGenerationStrategy <|.. Base62Strategy
    URLShortenerService o--> URLRepository
    URLShortenerService o--> KeyGenerationStrategy
    URLShortenerService o--> Observer
    URLShortenerService ..> ShortenedURL : creates
    URLShortenerService ..> EventType : uses
    InMemoryURLRepository o--> ShortenedURL
    AnalyticsService ..> EventType : uses
```

## Complexity Analysis

| Operation | Time | Extra space | Assumptions |
|---|---|---|---|
| Resolve a key | $O(1)$ | $O(1)$ | Expected in-memory lookup, excluding analytics. |
| Encode a numeric ID | $O(\log N)$ | $O(\log N)$ | A positive ID N takes logarithmically many Base62 digits. |

---

## Project Layout

```text
design-url-shortener/
├── README.md
└── src/
    ├── main/java/com/systemdesign/lld/urlshortener/
    │   ├── enum/
    │   │   └── EventType.java              # URL_CREATED, URL_ACCESSED
    │   ├── observer/
    │   │   ├── AnalyticsService.java       # Observer · update()
    │   │   └── Observer.java               # update()
    │   ├── repository/
    │   │   ├── InMemoryURLRepository.java  # URLRepository · save(), findByKey()
    │   │   └── URLRepository.java          # save(), findByKey()
    │   ├── strategy/
    │   │   ├── Base62Strategy.java         # KeyGenerationStrategy · generateKey()
    │   │   ├── KeyGenerationStrategy.java  # generateKey()
    │   │   ├── RandomStrategy.java         # KeyGenerationStrategy · generateKey()
    │   │   └── UUIDStrategy.java           # KeyGenerationStrategy · generateKey()
    │   ├── ShortenedURL.java               # longURL, shortKey, creationDate, this
    │   ├── URLShortenerDemo.java           # Run the course scenarios
    │   └── URLShortenerService.java        # configure(), shorten()
    └── test/java/com/systemdesign/lld/urlshortener/
        └── UrlShortenerTest.java           # Unique generated keys
```

<details>
<summary>Browse source files</summary>

| Folder | Source files |
|---|---|
| `enum` | [EventType.java](./src/main/java/com/systemdesign/lld/urlshortener/enum/EventType.java) |
| `observer` | [AnalyticsService.java](./src/main/java/com/systemdesign/lld/urlshortener/observer/AnalyticsService.java) · [Observer.java](./src/main/java/com/systemdesign/lld/urlshortener/observer/Observer.java) |
| `repository` | [InMemoryURLRepository.java](./src/main/java/com/systemdesign/lld/urlshortener/repository/InMemoryURLRepository.java) · [URLRepository.java](./src/main/java/com/systemdesign/lld/urlshortener/repository/URLRepository.java) |
| `strategy` | [Base62Strategy.java](./src/main/java/com/systemdesign/lld/urlshortener/strategy/Base62Strategy.java) · [KeyGenerationStrategy.java](./src/main/java/com/systemdesign/lld/urlshortener/strategy/KeyGenerationStrategy.java) · [RandomStrategy.java](./src/main/java/com/systemdesign/lld/urlshortener/strategy/RandomStrategy.java) · [UUIDStrategy.java](./src/main/java/com/systemdesign/lld/urlshortener/strategy/UUIDStrategy.java) |
| Main | [ShortenedURL.java](./src/main/java/com/systemdesign/lld/urlshortener/ShortenedURL.java) · [URLShortenerDemo.java](./src/main/java/com/systemdesign/lld/urlshortener/URLShortenerDemo.java) · [URLShortenerService.java](./src/main/java/com/systemdesign/lld/urlshortener/URLShortenerService.java) |
| Local test | [UrlShortenerTest.java](./src/test/java/com/systemdesign/lld/urlshortener/UrlShortenerTest.java) |

</details>

---

## Quickstart

[Code Implementation](https://algomaster.io/learn/low-level-design/design-url-shortener#4-code-implementation) · [Run and Test](https://algomaster.io/learn/low-level-design/design-url-shortener#5-run-and-test)

From this folder, run the local check for **unique generated keys** and then the course demo with JDK 25.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.lld.urlshortener.UrlShortenerTest
java -cp "$classes" com.systemdesign.lld.urlshortener.URLShortenerDemo
```

<details>
<summary>Sample output from one run</summary>

```text
Passed — Unique generated keys

--- URL Shortener Service Initialized ---

Shortening: https://www.verylongurl.com/with/lots/of/path/segments/and/query/params?id=123&user=test
[Analytics] URL Created: Key=baaaab, Original=https://www.verylongurl.com/with/lots/of/path/segments/and/query/params?id=123&user=test
Generated Short URL: http://short.ly/baaaab

Shortening the same URL again...
Generated Short URL: http://short.ly/baaaab
SUCCESS: The system correctly returned the existing short URL.

Shortening: https://www.anotherdomain.com/page.html
[Analytics] URL Created: Key=baaaac, Original=https://www.anotherdomain.com/page.html
Generated Short URL: http://short.ly/baaaac

--- Resolving and Tracking Clicks ---
[Analytics] URL Accessed: Key=baaaab, Clicks=1
Resolved http://short.ly/baaaab -> https://www.verylongurl.com/with/lots/of/path/segments/and/query/params?id=123&user=test
[Analytics] URL Accessed: Key=baaaab, Clicks=2
Resolved http://short.ly/baaaab -> https://www.verylongurl.com/with/lots/of/path/segments/and/query/params?id=123&user=test
[Analytics] URL Accessed: Key=baaaac, Clicks=1
Resolved http://short.ly/baaaac -> https://www.anotherdomain.com/page.html

Resolving a non-existent URL...
No original URL found for http://short.ly/nonexistent
```

</details>

---

## Concurrency and Thread Safety

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-url-shortener#6-concurrency-and-thread-safety)

Atomic identifiers and click counters cover individual updates. Publishing the short code and reverse lookup for one URL spans two maps.

<details>
<summary>Concurrency snippets · read in context</summary>

```java
public boolean saveIfAbsent(ShortenedURL url) {

    if (keyToUrlMap.putIfAbsent(url.getShortKey(), url) == null) {
        longUrlToKeyMap.put(url.getLongURL(), url.getShortKey());
        return true;
    }
    return false;
}

private ShortenedURL claimUniqueKey(String longURL) {
    for (int i = 0; i < MAX_RETRIES; i++) {
        String key = keyGenerationStrategy.generateKey(urlRepository.getNextId());
        ShortenedURL candidate = new ShortenedURL.Builder(longURL, key).build();
        if (urlRepository.saveIfAbsent(candidate)) {
            return candidate;
        }
    }
    throw new RuntimeException("Failed to claim a unique short key");
}
```

```java
private final AtomicLong idCounter = new AtomicLong(1);

@Override
public long getNextId() {
    return idCounter.getAndIncrement();
}
```

</details>

---

## Extensions

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-url-shortener#7-extensions)

These are follow-up snippets from the lesson. They assume the surrounding classes and stay separate from the runnable demo.

<details>
<summary>Custom Aliases</summary>

```java
public String shortenWithAlias(String longURL, String alias) {
    ShortenedURL url = new ShortenedURL.Builder(longURL, alias).build();
    if (!urlRepository.saveIfAbsent(url)) {
        throw new RuntimeException("Alias already taken: " + alias);
    }
    notifyObservers(EventType.URL_CREATED, url);
    return domain + alias;
}
```

</details>

<details>
<summary>Link Expiration</summary>

```java
public boolean isExpired() {
    return expiryDate != null && LocalDateTime.now().isAfter(expiryDate);
}

public Optional<String> resolve(String shortURL) {
    if (!shortURL.startsWith(domain)) {
        return Optional.empty();
    }
    String shortKey = shortURL.replace(domain, "");
    Optional<ShortenedURL> found = urlRepository.findByKey(shortKey);
    if (found.isEmpty() || found.get().isExpired()) {
        return Optional.empty();
    }
    notifyObservers(EventType.URL_ACCESSED, found.get());
    return Optional.of(found.get().getLongURL());
}
```

</details>

<details>
<summary>Click Analytics with Metadata</summary>

```java
class DetailedAnalyticsObserver implements Observer {
    private final Map<String, List<ClickEvent>> events = new ConcurrentHashMap<>();

    @Override
    public void update(EventType type, ShortenedURL url) {
        if (type == EventType.URL_ACCESSED) {
            events.computeIfAbsent(url.getShortKey(), k -> new CopyOnWriteArrayList<>())
                  .add(new ClickEvent(LocalDateTime.now()));
        }
    }
}
```

</details>
