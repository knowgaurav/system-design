# Design LinkedIn

> **Track** Low-Level Design · **Stack** Java 25 · **Key concepts** Connection graph, mutual contacts

Register profiles, search by skill, exchange invitations and recommend second-degree connections.

← [Back to Low-Level Design](../../README.md)

## Design Overview

```mermaid
classDiagram
    direction TB
    class LinkedInDemo {
        +main()
    }
    class LinkedInSystem {
        +register()
        +invite()
        +accept()
        +search()
    }
    class NewsFeedService {
        +observe()
        +publish()
        +like()
        +likes()
    }
    class ConnectionService {
        +connect()
        +accept()
    }
    class Profile
    class Member
    class Subject {
        +observe()
        +send()
    }
    class ConnectionStatus
    LinkedInDemo ..> LinkedInSystem
    LinkedInDemo ..> Profile
    LinkedInSystem ..> NewsFeedService
    LinkedInSystem ..> Profile
    NewsFeedService ..> Subject
    ConnectionService ..> LinkedInSystem
    ConnectionService ..> ConnectionStatus
    Member ..> Profile
```

### Rules and scope

Accepting an invitation creates a bidirectional connection. Recommendations exclude the viewer and existing contacts, then break ties by name.

## Complexity and Trade-offs

For D edges visited through friends and K candidates, recommendations take O(D + K log K). Computing them on demand avoids updating cached suggestions on every accepted invitation.

## Extensions

Endorsements, recommendations, direct messages, jobs, applications and profile and post search.

Messages are limited to connections. Search performs case-insensitive substring matching and keeps one application per member per vacancy.

## Concurrency and Thread Safety

A single member graph protects connection acceptance, endorsements and likes. Notifications are appended only for new likes. Search returns snapshots.

## Test Coverage

- **Behavior**  [`secondDegree`](./src/test/java/com/systemdesign/lld/linkedin/LinkedInTest.java), [`invalidInvite`](./src/test/java/com/systemdesign/lld/linkedin/LinkedInTest.java), [`mutualRanking`](./src/test/java/com/systemdesign/lld/linkedin/LinkedInTest.java), [`applications`](./src/test/java/com/systemdesign/lld/linkedin/LinkedInTest.java), [`messagesAndSkills`](./src/test/java/com/systemdesign/lld/linkedin/LinkedInTest.java), [`connectionToFeed`](./src/test/java/com/systemdesign/lld/linkedin/LinkedInTest.java)
- **Concurrency**  [`parallelLikes`](./src/main/java/com/systemdesign/lld/linkedin/concurrency/ConcurrencyDemo.java)

## Project Layout

**Entry points**

- [`LinkedInDemo.java`](./src/main/java/com/systemdesign/lld/linkedin/LinkedInDemo.java)
- [`LinkedInSystem.java`](./src/main/java/com/systemdesign/lld/linkedin/LinkedInSystem.java)

**concurrency**

- [`ConcurrencyDemo.java`](./src/main/java/com/systemdesign/lld/linkedin/concurrency/ConcurrencyDemo.java)

**enums**

- [`ConnectionStatus.java`](./src/main/java/com/systemdesign/lld/linkedin/enums/ConnectionStatus.java)
- [`NotificationType.java`](./src/main/java/com/systemdesign/lld/linkedin/enums/NotificationType.java)

**models**

- [`Comment.java`](./src/main/java/com/systemdesign/lld/linkedin/models/Comment.java)
- [`Connection.java`](./src/main/java/com/systemdesign/lld/linkedin/models/Connection.java)
- [`Education.java`](./src/main/java/com/systemdesign/lld/linkedin/models/Education.java)
- [`Experience.java`](./src/main/java/com/systemdesign/lld/linkedin/models/Experience.java)
- [`Like.java`](./src/main/java/com/systemdesign/lld/linkedin/models/Like.java)
- [`Member.java`](./src/main/java/com/systemdesign/lld/linkedin/models/Member.java)
- [`NewsFeed.java`](./src/main/java/com/systemdesign/lld/linkedin/models/NewsFeed.java)
- [`Notification.java`](./src/main/java/com/systemdesign/lld/linkedin/models/Notification.java)
- [`Post.java`](./src/main/java/com/systemdesign/lld/linkedin/models/Post.java)
- [`Profile.java`](./src/main/java/com/systemdesign/lld/linkedin/models/Profile.java)

**observer**

- [`NotificationObserver.java`](./src/main/java/com/systemdesign/lld/linkedin/observer/NotificationObserver.java)
- [`Subject.java`](./src/main/java/com/systemdesign/lld/linkedin/observer/Subject.java)

**services**

- [`ConnectionService.java`](./src/main/java/com/systemdesign/lld/linkedin/services/ConnectionService.java)
- [`NewsFeedService.java`](./src/main/java/com/systemdesign/lld/linkedin/services/NewsFeedService.java)
- [`SearchService.java`](./src/main/java/com/systemdesign/lld/linkedin/services/SearchService.java)

**strategy**

- [`ChronologicalSortStrategy.java`](./src/main/java/com/systemdesign/lld/linkedin/strategy/ChronologicalSortStrategy.java)
- [`FeedSortingStrategy.java`](./src/main/java/com/systemdesign/lld/linkedin/strategy/FeedSortingStrategy.java)

**tests**

- [`LinkedInTest.java`](./src/test/java/com/systemdesign/lld/linkedin/LinkedInTest.java)

## Quickstart

From the project directory, run these commands with JDK 25.

```bash
javac -Xlint:all -Werror -d out $(find src -name '*.java')
java -cp out com.systemdesign.lld.linkedin.LinkedInTest
java -cp out com.systemdesign.lld.linkedin.LinkedInDemo
java -cp out com.systemdesign.lld.linkedin.concurrency.ConcurrencyDemo
```

### Verified Output

```text
  [PASS] secondDegree
  [PASS] invalidInvite
  [PASS] mutualRanking
  [PASS] applications
  [PASS] messagesAndSkills
  [PASS] parallelLikes
  [PASS] connectionToFeed
Results: 7 passed, 0 failed
[Jo Hello]
[]
Verified parallelLikes
```
