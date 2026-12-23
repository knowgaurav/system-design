# Design URL Shortener

> **Track** Low-Level Design · **Stack** Java 25 · **Key concepts** Base62, aliases, expiry

Create generated or custom aliases for HTTP and HTTPS destinations, then resolve live aliases and count visits.

← [Back to Low-Level Design](../../README.md)

## Design Overview

```mermaid
classDiagram
    direction TB
    class URLShortenerDemo {
        +main()
    }
    class URLShortenerService {
        +encode()
        +shorten()
        +custom()
        +resolve()
    }
    class RandomStrategy {
        +key()
    }
    class InMemoryURLRepository {
        +get()
        +putIfAbsent()
    }
    class AnalyticsService {
        +onEvent()
        +clicks()
    }
    class Base62Strategy {
        +key()
    }
    class Click {
        +type()
    }
    class EventType
    URLShortenerDemo ..> URLShortenerService
    URLShortenerService ..> InMemoryURLRepository
    URLShortenerService ..> AnalyticsService
    URLShortenerService ..> Base62Strategy
    URLShortenerService ..> Click
    RandomStrategy ..> URLShortenerService
    AnalyticsService ..> Click
    Base62Strategy ..> URLShortenerService
    Click ..> EventType
```

### Rules and scope

Both alias types share one namespace. Generated codes skip occupied values. Expired links keep their codes, preventing old references from pointing to new destinations.

## Complexity and Trade-offs

Resolution takes expected O(1) map operations. Generating a candidate uses O(log₆₂ N) digits for counter N. Never recycling aliases makes storage grow with all issued links.

## Extensions

Custom aliases, selectable key generation, expiration and per-click metadata.

Click events retain timestamp, referrer and client. The analytics store keeps full detail in memory. Expired links never increment counters.

## Concurrency and Thread Safety

The service lock covers generation and collision checks. A separate deduplicating API returns the same generated key for an identical URL and expiry while explicit aliases remain distinct.

## Test Coverage

- **Behavior**  [`aliasCollision`](./src/test/java/com/systemdesign/lld/urlshortener/UrlShortenerTest.java), [`expiry`](./src/test/java/com/systemdesign/lld/urlshortener/UrlShortenerTest.java), [`base62Rollover`](./src/test/java/com/systemdesign/lld/urlshortener/UrlShortenerTest.java), [`analytics`](./src/test/java/com/systemdesign/lld/urlshortener/UrlShortenerTest.java), [`alternativeKeys`](./src/test/java/com/systemdesign/lld/urlshortener/UrlShortenerTest.java), [`randomKeyAnalytics`](./src/test/java/com/systemdesign/lld/urlshortener/UrlShortenerTest.java)
- **Concurrency**  [`duplicateUrl`](./src/main/java/com/systemdesign/lld/urlshortener/concurrency/ConcurrencyDemo.java)

The course tree labels one directory `enum`. Its Java package is `enums` because `enum` is a keyword. IDEs that infer package names from directories may flag the mismatch. The commands below compile the files explicitly.

## Project Layout

**Entry points**

- [`ShortenedURL.java`](./src/main/java/com/systemdesign/lld/urlshortener/ShortenedURL.java)
- [`URLShortenerDemo.java`](./src/main/java/com/systemdesign/lld/urlshortener/URLShortenerDemo.java)
- [`URLShortenerService.java`](./src/main/java/com/systemdesign/lld/urlshortener/URLShortenerService.java)

**concurrency**

- [`ConcurrencyDemo.java`](./src/main/java/com/systemdesign/lld/urlshortener/concurrency/ConcurrencyDemo.java)

**enum**

- [`EventType.java`](./src/main/java/com/systemdesign/lld/urlshortener/enum/EventType.java)

**extensions**

- [`Click.java`](./src/main/java/com/systemdesign/lld/urlshortener/extensions/Click.java)

**observer**

- [`AnalyticsService.java`](./src/main/java/com/systemdesign/lld/urlshortener/observer/AnalyticsService.java)
- [`Observer.java`](./src/main/java/com/systemdesign/lld/urlshortener/observer/Observer.java)

**repository**

- [`InMemoryURLRepository.java`](./src/main/java/com/systemdesign/lld/urlshortener/repository/InMemoryURLRepository.java)
- [`URLRepository.java`](./src/main/java/com/systemdesign/lld/urlshortener/repository/URLRepository.java)

**strategy**

- [`Base62Strategy.java`](./src/main/java/com/systemdesign/lld/urlshortener/strategy/Base62Strategy.java)
- [`KeyGenerationStrategy.java`](./src/main/java/com/systemdesign/lld/urlshortener/strategy/KeyGenerationStrategy.java)
- [`RandomStrategy.java`](./src/main/java/com/systemdesign/lld/urlshortener/strategy/RandomStrategy.java)
- [`UUIDStrategy.java`](./src/main/java/com/systemdesign/lld/urlshortener/strategy/UUIDStrategy.java)

**tests**

- [`UrlShortenerTest.java`](./src/test/java/com/systemdesign/lld/urlshortener/UrlShortenerTest.java)

## Quickstart

From the project directory, run these commands with JDK 25.

```bash
javac -Xlint:all -Werror -d out $(find src -name '*.java')
java -cp out com.systemdesign.lld.urlshortener.UrlShortenerTest
java -cp out com.systemdesign.lld.urlshortener.URLShortenerDemo
java -cp out com.systemdesign.lld.urlshortener.concurrency.ConcurrencyDemo
```

### Verified Output

```text
  [PASS] aliasCollision
  [PASS] expiry
  [PASS] base62Rollover
  [PASS] analytics
  [PASS] alternativeKeys
  [PASS] duplicateUrl
  [PASS] randomKeyAnalytics
Results: 7 passed, 0 failed
[Click[code=help, time=1970-01-01T00:00:00Z, referrer=docs, client=web]]
Verified duplicateUrl
```
