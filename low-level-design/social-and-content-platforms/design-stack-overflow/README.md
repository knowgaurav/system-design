# Design Stack Overflow

> **Track** Low-Level Design · **Stack** Java 25 · **Key concepts** Tags, voting, acceptance

Post tagged questions, contribute answers and rank them by acceptance, score and submission order.

← [Back to Low-Level Design](../../README.md)

## Design Overview

```mermaid
classDiagram
    direction TB
    class StackOverflowDemo {
        +main()
    }
    class StackOverflowService {
        +ask()
        +tagged()
        +answer()
        +vote()
    }
    class KeywordSearchStrategy {
        +matches()
    }
    class Question {
        +author()
    }
    class UserSearchStrategy {
        +matches()
    }
    class TagSearchStrategy {
        +matches()
    }
    class ReputationManager {
        +onEvent()
        +points()
    }
    class Post {
        +author()
        +score()
    }
    StackOverflowDemo ..> StackOverflowService
    StackOverflowDemo ..> KeywordSearchStrategy
    StackOverflowService ..> Question
    StackOverflowService ..> ReputationManager
    StackOverflowService ..> Post
    KeywordSearchStrategy ..> Question
    Question ..> Post
    UserSearchStrategy ..> Question
    TagSearchStrategy ..> Question
```

### Rules and scope

A voter can change or withdraw a vote. Authors cannot vote on their own answers. Only the question author can select the accepted answer.

## Complexity and Trade-offs

Storing votes per user makes vote changes easy to audit. Ranking A answers with V votes costs O(V + A log A) because scores are recomputed on read.

## Extensions

Reputation and badges, keyword and tag search, revision history for questions and answers.

Title search scans the questions. Edits retain previous text for inspection, trading memory for a simple audit trail.

## Concurrency and Thread Safety

Votes, acceptance changes and reputation deltas share the forum lock. Changing an existing vote applies only its delta.

## Test Coverage

- **Behavior**  [`voteReplacement`](./src/test/java/com/systemdesign/lld/stackoverflow/StackOverflowTest.java), [`acceptedFirst`](./src/test/java/com/systemdesign/lld/stackoverflow/StackOverflowTest.java), [`retractVote`](./src/test/java/com/systemdesign/lld/stackoverflow/StackOverflowTest.java), [`edits`](./src/test/java/com/systemdesign/lld/stackoverflow/StackOverflowTest.java), [`acceptanceTransfer`](./src/test/java/com/systemdesign/lld/stackoverflow/StackOverflowTest.java), [`voteAndSearch`](./src/test/java/com/systemdesign/lld/stackoverflow/StackOverflowTest.java)
- **Concurrency**  [`parallelVotes`](./src/main/java/com/systemdesign/lld/stackoverflow/concurrency/ConcurrencyDemo.java)

## Project Layout

**Entry points**

- [`StackOverflowDemo.java`](./src/main/java/com/systemdesign/lld/stackoverflow/StackOverflowDemo.java)
- [`StackOverflowService.java`](./src/main/java/com/systemdesign/lld/stackoverflow/StackOverflowService.java)

**concurrency**

- [`ConcurrencyDemo.java`](./src/main/java/com/systemdesign/lld/stackoverflow/concurrency/ConcurrencyDemo.java)

**entities**

- [`Answer.java`](./src/main/java/com/systemdesign/lld/stackoverflow/entities/Answer.java)
- [`Comment.java`](./src/main/java/com/systemdesign/lld/stackoverflow/entities/Comment.java)
- [`Content.java`](./src/main/java/com/systemdesign/lld/stackoverflow/entities/Content.java)
- [`Event.java`](./src/main/java/com/systemdesign/lld/stackoverflow/entities/Event.java)
- [`Post.java`](./src/main/java/com/systemdesign/lld/stackoverflow/entities/Post.java)
- [`Question.java`](./src/main/java/com/systemdesign/lld/stackoverflow/entities/Question.java)
- [`Tag.java`](./src/main/java/com/systemdesign/lld/stackoverflow/entities/Tag.java)
- [`User.java`](./src/main/java/com/systemdesign/lld/stackoverflow/entities/User.java)

**enums**

- [`EventType.java`](./src/main/java/com/systemdesign/lld/stackoverflow/enums/EventType.java)
- [`VoteType.java`](./src/main/java/com/systemdesign/lld/stackoverflow/enums/VoteType.java)

**observer**

- [`PostObserver.java`](./src/main/java/com/systemdesign/lld/stackoverflow/observer/PostObserver.java)
- [`ReputationManager.java`](./src/main/java/com/systemdesign/lld/stackoverflow/observer/ReputationManager.java)

**strategy**

- [`KeywordSearchStrategy.java`](./src/main/java/com/systemdesign/lld/stackoverflow/strategy/KeywordSearchStrategy.java)
- [`SearchStrategy.java`](./src/main/java/com/systemdesign/lld/stackoverflow/strategy/SearchStrategy.java)
- [`TagSearchStrategy.java`](./src/main/java/com/systemdesign/lld/stackoverflow/strategy/TagSearchStrategy.java)
- [`UserSearchStrategy.java`](./src/main/java/com/systemdesign/lld/stackoverflow/strategy/UserSearchStrategy.java)

**tests**

- [`StackOverflowTest.java`](./src/test/java/com/systemdesign/lld/stackoverflow/StackOverflowTest.java)

## Quickstart

From the project directory, run these commands with JDK 25.

```bash
javac -Xlint:all -Werror -d out $(find src -name '*.java')
java -cp out com.systemdesign.lld.stackoverflow.StackOverflowTest
java -cp out com.systemdesign.lld.stackoverflow.StackOverflowDemo
java -cp out com.systemdesign.lld.stackoverflow.concurrency.ConcurrencyDemo
```

### Verified Output

```text
  [PASS] voteReplacement
  [PASS] acceptedFirst
  [PASS] retractVote
  [PASS] edits
  [PASS] acceptanceTransfer
  [PASS] parallelVotes
  [PASS] voteAndSearch
Results: 7 passed, 0 failed
Contributor score = 25
[1]
Verified parallelVotes
```
