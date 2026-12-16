# Design Notification System

> **Track** Low-Level Design · **Stack** Java 25 · **Key Concepts** `Builder`, `Gateway`, `Retry Decorator`, `Executor`

`Builder` assembles a `Notification` for a `Recipient`. `NotificationService` dispatches by channel through `NotificationGateway`. `RetryableGatewayDecorator` wraps delivery so email, SMS and push can share the retry rule.

← [Back to Low-Level Design](../../README.md) · [AlgoMaster · 3.3 Full Class Diagram](https://algomaster.io/learn/low-level-design/design-notification-system#3-3-full-class-diagram)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

---

## Interview Revision

**Walkthrough**  A scheduled message becomes due after the recipient opted out. Recheck the chosen channel before dispatch. If an eligible gateway fails transiently, retry within the attempt limit.

**Trace the demo** · [NotificationSystemDemo](./src/main/java/com/systemdesign/lld/notifications/NotificationSystemDemo.java)

Email, SMS and push run on workers. Their console lines can interleave. Match each recipient with the delivery channel, then check that the executor shuts down.

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Why separate message construction from delivery?** | Subject and message validation happen once. The gateway translates a completed notification into a channel-specific operation. |
| **Why back off after a failure?** | Repeated immediate attempts can overload a struggling gateway. Increase the delay after transient failures and retain exhausted messages for inspection. |
| **Does executor submission guarantee delivery?** | Submission only accepts work for processing. The gateway can fail later, so track attempts and final outcomes separately. |
| **When do template values get resolved?** | Validate required placeholders before submitting the notification. Preserve the rendered message across retries so the recipient sees the same content. |

---

## Design Overview

The diagram follows the course model. The [project layout](#project-layout) maps it to Java files.

```mermaid
classDiagram
    direction TB
    class NotificationType {
        <<enumeration>>
        EMAIL
        SMS
        PUSH
    }

    class Recipient {
        -String userId
        -Optional~String~ email
        -Optional~String~ phoneNumber
        -Optional~String~ pushToken
        +Recipient(String userId, String email, String phoneNumber, String pushToken)
    }

    class Notification {
        -String id
        -Recipient recipient
        -NotificationType type
        -String message
        -String subject
    }

    class Builder {
        -Recipient recipient
        -NotificationType type
        -String message
        -String subject
        +Builder(Recipient recipient, NotificationType type)
        +message(String message) Builder
        +subject(String subject) Builder
        +build() Notification
    }

    class NotificationGateway {
        <<interface>>
        +send(Notification notification) void
    }

    class EmailGateway {
        +send(Notification notification) void
    }

    class SmsGateway {
        +send(Notification notification) void
    }

    class PushGateway {
        +send(Notification notification) void
    }

    class RetryableGatewayDecorator {
        -NotificationGateway wrappedGateway
        -int maxAttempts
        -long retryDelayMillis
        +RetryableGatewayDecorator(NotificationGateway wrappedGateway, int maxAttempts, long retryDelayMillis)
        +send(Notification notification) void
    }

    class NotificationFactory {
        -Map~NotificationType, NotificationGateway~ gatewayMap
        +createGateway(NotificationType type) NotificationGateway
    }

    class NotificationService {
        -ExecutorService executor
        -Map~NotificationType, NotificationGateway~ retryableGateways
        +NotificationService(int poolSize)
        +sendNotification(Notification notification) void
        +shutdown() void
    }

    NotificationGateway <|.. EmailGateway
    NotificationGateway <|.. SmsGateway
    NotificationGateway <|.. PushGateway
    NotificationGateway <|.. RetryableGatewayDecorator
    RetryableGatewayDecorator o--> NotificationGateway : wraps
    Notification *-- Builder : inner class
    Notification o--> Recipient
    Notification --> NotificationType
    NotificationFactory ..> NotificationGateway : creates
    NotificationService ..> NotificationFactory : uses
    NotificationService ..> RetryableGatewayDecorator : uses
```

## Complexity Analysis

| Operation | Time | Extra space | Assumptions |
|---|---|---|---|
| Choose a gateway | $O(1)$ | $O(1)$ | Expected lookup by notification type. |
| Run a retry loop | $O(A)$ | $O(1)$ | At most A attempts, excluding remote latency and waits. |

---

## Project Layout

```text
design-notification-system/
├── README.md
└── src/
    ├── main/java/com/systemdesign/lld/notifications/
    │   ├── decorator/
    │   │   └── RetryableGatewayDecorator.java  # NotificationGateway · send()
    │   ├── entities/
    │   │   ├── Notification.java               # id, recipient, type, message
    │   │   └── Recipient.java                  # userId, email, phoneNumber, pushToken
    │   ├── enum/
    │   │   └── NotificationType.java           # EMAIL, SMS, PUSH
    │   ├── factory/
    │   │   └── NotificationFactory.java        # createGateway(), buildGateway()
    │   ├── strategy/
    │   │   ├── EmailGateway.java               # NotificationGateway · send()
    │   │   ├── NotificationGateway.java        # DeliveryException, NotificationGateway
    │   │   ├── PushGateway.java                # NotificationGateway · send()
    │   │   └── SmsGateway.java                 # NotificationGateway · send()
    │   ├── NotificationService.java            # gatewayFor(), sendNotification()
    │   └── NotificationSystemDemo.java         # Run the course scenarios
    └── test/java/com/systemdesign/lld/notifications/
        └── NotificationServiceTest.java        # Message validation and delivery type
```

<details>
<summary>Browse source files</summary>

| Folder | Source files |
|---|---|
| `decorator` | [RetryableGatewayDecorator.java](./src/main/java/com/systemdesign/lld/notifications/decorator/RetryableGatewayDecorator.java) |
| `entities` | [Notification.java](./src/main/java/com/systemdesign/lld/notifications/entities/Notification.java) · [Recipient.java](./src/main/java/com/systemdesign/lld/notifications/entities/Recipient.java) |
| `enum` | [NotificationType.java](./src/main/java/com/systemdesign/lld/notifications/enum/NotificationType.java) |
| `factory` | [NotificationFactory.java](./src/main/java/com/systemdesign/lld/notifications/factory/NotificationFactory.java) |
| `strategy` | [EmailGateway.java](./src/main/java/com/systemdesign/lld/notifications/strategy/EmailGateway.java) · [NotificationGateway.java](./src/main/java/com/systemdesign/lld/notifications/strategy/NotificationGateway.java) · [PushGateway.java](./src/main/java/com/systemdesign/lld/notifications/strategy/PushGateway.java) · [SmsGateway.java](./src/main/java/com/systemdesign/lld/notifications/strategy/SmsGateway.java) |
| Main | [NotificationService.java](./src/main/java/com/systemdesign/lld/notifications/NotificationService.java) · [NotificationSystemDemo.java](./src/main/java/com/systemdesign/lld/notifications/NotificationSystemDemo.java) |
| Local test | [NotificationServiceTest.java](./src/test/java/com/systemdesign/lld/notifications/NotificationServiceTest.java) |

</details>

---

## Quickstart

[Code Implementation](https://algomaster.io/learn/low-level-design/design-notification-system#4-code-implementation) · [Run and Test](https://algomaster.io/learn/low-level-design/design-notification-system#5-run-and-test)

From this folder, run the local check for **message validation and delivery type** and then the course demo with JDK 25.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.lld.notifications.NotificationServiceTest
java -cp "$classes" com.systemdesign.lld.notifications.NotificationSystemDemo
```

<details>
<summary>Sample output from one run</summary>

```text
Passed — Message validation and delivery type

--- Sending SMS ---
--- Sending PUSH Notification ---
--- Sending EMAIL ---
To Device Token: pushToken123
Title: New Message
Body: You have a new message from Jane.
---------------------------------

To: john.doe@example.com
To: +15551234567
Message: Your order for Digital Clock is confirmed
-------------------

Subject: Welcome!
Body: Welcome to notification system
---------------------


Shutting down the notification system...
System shut down successfully.
```

</details>

---

## Concurrency and Thread Safety

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-notification-system#6-concurrency-and-thread-safety)

The executor can dispatch multiple deliveries at once. A retry after a timeout may repeat a successful send. Tie retries to the original notification and recipient.

<details>
<summary>Concurrency snippets · read in context</summary>

```java
private static final Map<NotificationType, NotificationGateway> gatewayMap =
        new ConcurrentHashMap<>();

public static NotificationGateway createGateway(NotificationType type) {

    return gatewayMap.computeIfAbsent(type, NotificationFactory::build);
}
```

```java
private final AtomicInteger smsCount = new AtomicInteger(0);
private static final int LIMIT_PER_WINDOW = 100;

public boolean tryReserveSmsSlot() {

    int current = smsCount.incrementAndGet();
    if (current > LIMIT_PER_WINDOW) {
        smsCount.decrementAndGet();
        return false;
    }
    return true;
}
```

</details>

---

## Extensions

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-notification-system#7-extensions)

These are follow-up snippets from the lesson. They assume the surrounding classes and stay separate from the runnable demo.

<details>
<summary>Scheduled and Delayed Notifications</summary>

```java
private final ScheduledExecutorService scheduler =
        Executors.newScheduledThreadPool(2);

public void scheduleNotification(Notification notification, long delaySeconds) {
    scheduler.schedule(
            () -> sendNotification(notification),
            delaySeconds,
            TimeUnit.SECONDS);
}
```

</details>

<details>
<summary>Message Templates with Placeholders</summary>

```java
public class MessageTemplate {
    private final String rawText;

    public MessageTemplate(String rawText) {
        this.rawText = rawText;
    }

    public String render(Map<String, String> values) {
        String result = rawText;
        for (Map.Entry<String, String> e : values.entrySet()) {
            result = result.replace("{" + e.getKey() + "}", e.getValue());
        }
        return result;
    }
}
```

</details>

<details>
<summary>Per-User Channel Preferences and Opt-Out</summary>

```java
public class NotificationPreferences {

    private final Map<String, Set<NotificationType>> enabled = new ConcurrentHashMap<>();

    public boolean isEnabled(String userId, NotificationType type) {
        Set<NotificationType> set = enabled.get(userId);
        return set == null || set.contains(type);
    }

    public void optOut(String userId, NotificationType type) {
        enabled.computeIfAbsent(userId,
                k -> EnumSet.allOf(NotificationType.class)).remove(type);
    }
}
```

</details>

<details>
<summary>Retry with Exponential Backoff and Dead-Letter Queue</summary>

```java
public void send(Notification notification) {
    long delay = baseDelayMillis;
    for (int attempt = 1; attempt <= maxAttempts; attempt++) {
        try {
            wrapped.send(notification);
            return;
        } catch (Exception e) {
            if (attempt == maxAttempts) {
                deadLetterQueue.add(notification);
                return;
            }
            sleep(delay);
            delay *= 2;
        }
    }
}
```

</details>
