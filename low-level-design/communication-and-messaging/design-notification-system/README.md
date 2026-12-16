# Design Notification System

> **Track** Low-Level Design · **Stack** Java 25 · **Key concepts** Channel adapters, fallback, deduplication

Deliver a notice through a recipient’s preferred channels, stopping at the first success.

← [Back to Low-Level Design](../../README.md)

## Design Overview

```mermaid
classDiagram
    direction TB
    class NotificationSystemDemo {
        +main()
    }
    class NotificationFactory {
        +render()
        +gateway()
    }
    class NotificationService {
        +register()
        +prefer()
        +send()
        +optOut()
    }
    class Outbox {
        +schedule()
        +poll()
        +deadLetters()
    }
    class EmailGateway {
        +deliver()
    }
    class RetryableGatewayDecorator {
        +delay()
        +deliver()
    }
    class SmsGateway {
        +deliver()
    }
    class PushGateway {
        +deliver()
    }
    NotificationSystemDemo ..> NotificationFactory
    NotificationSystemDemo ..> NotificationService
    NotificationSystemDemo ..> Outbox
    NotificationSystemDemo ..> EmailGateway
    NotificationFactory ..> EmailGateway
    NotificationFactory ..> SmsGateway
    NotificationFactory ..> PushGateway
    Outbox ..> NotificationService
    Outbox ..> RetryableGatewayDecorator
```

### Rules and scope

A false result asks the service to try the next channel. Successful IDs prevent repeat sends. Failed attempts can be retried. Channels are synchronous and should avoid reentering the service.

## Complexity and Trade-offs

One send may try C channels. Holding the monitor through delivery serializes slow adapters. The in-memory receipt map loses its deduplication history on restart.

## Extensions

Scheduled templates, preference opt-out, exponential backoff, quotas and dead letters.

A local priority queue stores due instants. Failed sends retry after increasing delays. The transport is injected so tests never send messages.

## Concurrency and Thread Safety

Registration and delivery counters share a monitor. A single drainer advances each queued entry at most once per poll. Pending IDs deduplicate scheduled submissions.

## Test Coverage

- **Behavior**  [`fallbackAndDuplicate`](./src/test/java/com/systemdesign/lld/notifications/NotificationServiceTest.java), [`retryAfterFailure`](./src/test/java/com/systemdesign/lld/notifications/NotificationServiceTest.java), [`stopAtFirstSuccess`](./src/test/java/com/systemdesign/lld/notifications/NotificationServiceTest.java), [`deadLetter`](./src/test/java/com/systemdesign/lld/notifications/NotificationServiceTest.java), [`optOut`](./src/test/java/com/systemdesign/lld/notifications/NotificationServiceTest.java)
- **Concurrency**  [`oneDelivery`](./src/main/java/com/systemdesign/lld/notifications/concurrency/ConcurrencyDemo.java)

The course tree labels one directory `enum`. Its Java package is `enums` because `enum` is a keyword. IDEs that infer package names from directories may flag the mismatch. The commands below compile the files explicitly.

## Project Layout

**Entry points**

- [`NotificationService.java`](./src/main/java/com/systemdesign/lld/notifications/NotificationService.java)
- [`NotificationSystemDemo.java`](./src/main/java/com/systemdesign/lld/notifications/NotificationSystemDemo.java)

**concurrency**

- [`ConcurrencyDemo.java`](./src/main/java/com/systemdesign/lld/notifications/concurrency/ConcurrencyDemo.java)

**decorator**

- [`RetryableGatewayDecorator.java`](./src/main/java/com/systemdesign/lld/notifications/decorator/RetryableGatewayDecorator.java)

**entities**

- [`Notification.java`](./src/main/java/com/systemdesign/lld/notifications/entities/Notification.java)
- [`Recipient.java`](./src/main/java/com/systemdesign/lld/notifications/entities/Recipient.java)

**enum**

- [`NotificationType.java`](./src/main/java/com/systemdesign/lld/notifications/enum/NotificationType.java)

**extensions**

- [`Outbox.java`](./src/main/java/com/systemdesign/lld/notifications/extensions/Outbox.java)

**factory**

- [`NotificationFactory.java`](./src/main/java/com/systemdesign/lld/notifications/factory/NotificationFactory.java)

**strategy**

- [`EmailGateway.java`](./src/main/java/com/systemdesign/lld/notifications/strategy/EmailGateway.java)
- [`NotificationGateway.java`](./src/main/java/com/systemdesign/lld/notifications/strategy/NotificationGateway.java)
- [`PushGateway.java`](./src/main/java/com/systemdesign/lld/notifications/strategy/PushGateway.java)
- [`SmsGateway.java`](./src/main/java/com/systemdesign/lld/notifications/strategy/SmsGateway.java)

**tests**

- [`NotificationServiceTest.java`](./src/test/java/com/systemdesign/lld/notifications/NotificationServiceTest.java)

## Quickstart

From the project directory, run these commands with JDK 25.

```bash
javac -Xlint:all -Werror -d out $(find src -name '*.java')
java -cp out com.systemdesign.lld.notifications.NotificationServiceTest
java -cp out com.systemdesign.lld.notifications.NotificationSystemDemo
java -cp out com.systemdesign.lld.notifications.concurrency.ConcurrencyDemo
```

### Verified Output

```text
  [PASS] fallbackAndDuplicate
  [PASS] retryAfterFailure
  [PASS] stopAtFirstSuccess
  [PASS] deadLetter
  [PASS] optOut
  [PASS] oneDelivery
Results: 6 passed, 0 failed
Hi Sam
Verified oneDelivery
```
