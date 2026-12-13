# Design Stack Overflow

> **Track** Low-Level Design · **Stack** Java 25 · **Key Concepts** `Voting`, `Observer`, `Reputation`, `Search Strategy`

`Question` and `Answer` share the voting behavior of `Post`. `StackOverflowService` coordinates posting and acceptance. `ReputationManager` reacts to events so the vote logic can stay on the post.

← [Back to Low-Level Design](../../README.md) · [AlgoMaster · 3.3 Full Class Diagram](https://algomaster.io/learn/low-level-design/design-stack-overflow#3-3-full-class-diagram)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

---

## Interview Revision

> **Source note**  The inline listing repeats an `addComment` method and a local `sign` declaration in `StackOverflowService` and `ReputationManager`, respectively. Each appears once in the runnable source.

**Walkthrough**  A user changes an upvote to a downvote. The post loses two points relative to its previous count. The voter map must end with one downvote.

**Trace the demo** · [StackOverflowDemo](./src/main/java/com/systemdesign/lld/stackoverflow/StackOverflowDemo.java)

Follow the reputation totals after votes and acceptance. The final query combines author Alice with the `java` tag, so both criteria must hold.

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Why store both voters and a total?** | The total makes reads cheap. The map identifies repeated votes and tells the system what contribution to reverse on a change. |
| **Who accepts an answer?** | The question author selects an answer belonging to that question. Acceptance is separate from ranking answers by vote count. |
| **What must remain consistent during concurrent votes?** | Update the voter entry and count as one operation. Emit the corresponding reputation change exactly once for that transition. |
| **How should edits affect search and history?** | Retain the old revision, replace the searchable text and remove stale terms. Searching for a removed keyword should no longer return the edited title. |

---

## Design Overview

The diagram follows the course model. The [project layout](#project-layout) maps it to Java files.

```mermaid
classDiagram
    direction TB
    class VoteType {
        <<enumeration>>
        UPVOTE
        DOWNVOTE
    }

    class EventType {
        <<enumeration>>
        UPVOTE_QUESTION
        DOWNVOTE_QUESTION
        UPVOTE_ANSWER
        DOWNVOTE_ANSWER
        ACCEPT_ANSWER
    }

    class User {
        -String id
        -String name
        -AtomicInteger reputation
        +updateReputation(int change) void
    }

    class Tag {
        -String name
    }

    class Content {
        <<abstract>>
        #String id
        #String body
        #User author
        #LocalDateTime creationTime
    }

    class Post {
        <<abstract>>
        -int voteCount
        -Map~String, VoteType~ voters
        -List~Comment~ comments
        -List~PostObserver~ observers
        +addObserver(PostObserver observer) void
        #notifyObservers(Event event) void
        +addComment(Comment comment) void
        +vote(User user, VoteType voteType) void
    }

    class Question {
        -String title
        -Set~Tag~ tags
        -List~Answer~ answers
        -Answer acceptedAnswer
        +addAnswer(Answer answer) void
        +acceptAnswer(Answer answer) void
    }

    class Answer {
        -boolean isAccepted
    }

    class Comment {
        +Comment(String body, User author)
    }

    class Event {
        -EventType type
        -User actor
        -Post targetPost
        -boolean reversal
    }

    class PostObserver {
        <<interface>>
        +onPostEvent(Event event) void
    }

    class ReputationManager {
        +onPostEvent(Event event) void
    }

    class SearchStrategy {
        <<interface>>
        +filter(List~Question~ questions) List~Question~
    }

    class KeywordSearchStrategy {
        -String keyword
        +filter(List~Question~ questions) List~Question~
    }

    class TagSearchStrategy {
        -Tag tag
        +filter(List~Question~ questions) List~Question~
    }

    class UserSearchStrategy {
        -User user
        +filter(List~Question~ questions) List~Question~
    }

    class StackOverflowService {
        -Map~String, User~ users
        -Map~String, Question~ questions
        -Map~String, Answer~ answers
        -PostObserver reputationManager
        +createUser(String name) User
        +postQuestion(String userId, String title, String body, Set~Tag~ tags) Question
        +postAnswer(String userId, String questionId, String body) Answer
        +addComment(String userId, String postId, String body) Comment
        +voteOnPost(String userId, String postId, VoteType voteType) void
        +acceptAnswer(String questionId, String answerId) void
        +searchQuestions(List~SearchStrategy~ strategies) List~Question~
    }

    Content <|-- Post
    Content <|-- Comment
    Post <|-- Question
    Post <|-- Answer
    PostObserver <|.. ReputationManager
    SearchStrategy <|.. KeywordSearchStrategy
    SearchStrategy <|.. TagSearchStrategy
    SearchStrategy <|.. UserSearchStrategy
    Content o--> User : author
    Post o--> PostObserver : observers
    Post *-- Comment : comments
    Question o--> Tag : tags
    Question o--> Answer : answers
    Event --> EventType
    Event --> User : actor
    Event --> Post : targetPost
    Post ..> Event : creates
    Post ..> VoteType
    StackOverflowService *-- User : owns
    StackOverflowService *-- Question : owns
    StackOverflowService *-- Answer : owns
    StackOverflowService o--> ReputationManager
    StackOverflowService ..> SearchStrategy : uses
```

## Complexity Analysis

| Operation | Time | Extra space | Assumptions |
|---|---|---|---|
| Change a vote | $O(1)$ | $O(1)$ | Expected voter map update before notification. |
| Notify listeners | $O(L)$ | $O(1)$ | Visit L observers, excluding their own work. |

---

## Project Layout

```text
design-stack-overflow/
├── README.md
└── src/
    ├── main/java/com/systemdesign/lld/stackoverflow/
    │   ├── entities/
    │   │   ├── Answer.java                 # isAccepted
    │   │   ├── Comment.java                # Specializes Content
    │   │   ├── Content.java                # id, body, author, creationTime
    │   │   ├── Event.java                  # type, actor, targetPost, reversal
    │   │   ├── Post.java                   # addObserver(), notifyObservers()
    │   │   ├── Question.java               # addAnswer(), acceptAnswer()
    │   │   ├── Tag.java                    # name
    │   │   └── User.java                   # updateReputation()
    │   ├── enums/
    │   │   ├── EventType.java              # UPVOTE_QUESTION, DOWNVOTE_QUESTION, UPVOTE_ANSWER, DOWNVOTE_ANSWER …
    │   │   └── VoteType.java               # UPVOTE, DOWNVOTE
    │   ├── observer/
    │   │   ├── PostObserver.java           # onPostEvent()
    │   │   └── ReputationManager.java      # PostObserver · onPostEvent()
    │   ├── strategy/
    │   │   ├── KeywordSearchStrategy.java  # SearchStrategy · filter()
    │   │   ├── SearchStrategy.java         # filter()
    │   │   ├── TagSearchStrategy.java      # SearchStrategy · filter()
    │   │   └── UserSearchStrategy.java     # SearchStrategy · filter()
    │   ├── StackOverflowDemo.java          # Run the course scenarios
    │   └── StackOverflowService.java       # createUser(), postQuestion()
    └── test/java/com/systemdesign/lld/stackoverflow/
        └── StackOverflowTest.java          # Comments attached to the right post
```

<details>
<summary>Browse source files</summary>

| Folder | Source files |
|---|---|
| `entities` | [Answer.java](./src/main/java/com/systemdesign/lld/stackoverflow/entities/Answer.java) · [Comment.java](./src/main/java/com/systemdesign/lld/stackoverflow/entities/Comment.java) · [Content.java](./src/main/java/com/systemdesign/lld/stackoverflow/entities/Content.java) · [Event.java](./src/main/java/com/systemdesign/lld/stackoverflow/entities/Event.java) · [Post.java](./src/main/java/com/systemdesign/lld/stackoverflow/entities/Post.java) · [Question.java](./src/main/java/com/systemdesign/lld/stackoverflow/entities/Question.java) · [Tag.java](./src/main/java/com/systemdesign/lld/stackoverflow/entities/Tag.java) · [User.java](./src/main/java/com/systemdesign/lld/stackoverflow/entities/User.java) |
| `enums` | [EventType.java](./src/main/java/com/systemdesign/lld/stackoverflow/enums/EventType.java) · [VoteType.java](./src/main/java/com/systemdesign/lld/stackoverflow/enums/VoteType.java) |
| `observer` | [PostObserver.java](./src/main/java/com/systemdesign/lld/stackoverflow/observer/PostObserver.java) · [ReputationManager.java](./src/main/java/com/systemdesign/lld/stackoverflow/observer/ReputationManager.java) |
| `strategy` | [KeywordSearchStrategy.java](./src/main/java/com/systemdesign/lld/stackoverflow/strategy/KeywordSearchStrategy.java) · [SearchStrategy.java](./src/main/java/com/systemdesign/lld/stackoverflow/strategy/SearchStrategy.java) · [TagSearchStrategy.java](./src/main/java/com/systemdesign/lld/stackoverflow/strategy/TagSearchStrategy.java) · [UserSearchStrategy.java](./src/main/java/com/systemdesign/lld/stackoverflow/strategy/UserSearchStrategy.java) |
| Main | [StackOverflowDemo.java](./src/main/java/com/systemdesign/lld/stackoverflow/StackOverflowDemo.java) · [StackOverflowService.java](./src/main/java/com/systemdesign/lld/stackoverflow/StackOverflowService.java) |
| Local test | [StackOverflowTest.java](./src/test/java/com/systemdesign/lld/stackoverflow/StackOverflowTest.java) |

</details>

---

## Quickstart

[Code Implementation](https://algomaster.io/learn/low-level-design/design-stack-overflow#4-code-implementation) · [Run and Test](https://algomaster.io/learn/low-level-design/design-stack-overflow#5-run-and-test)

From this folder, run the local check for **comments attached to the right post** and then the course demo with JDK 25.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.lld.stackoverflow.StackOverflowTest
java -cp "$classes" com.systemdesign.lld.stackoverflow.StackOverflowDemo
```

<details>
<summary>Sample output from one run</summary>

```text
Passed — Comments attached to the right post

--- Alice posts a question ---
--- Current Reputations ---
Alice: 0
Bob: 0
Charlie: 0

--- Bob and Charlie post answers ---
--- Current Reputations ---
Alice: 0
Bob: 0
Charlie: 0

--- Voting Occurs ---
--- Current Reputations ---
Alice: 4
Bob: -2
Charlie: 10

--- Comments ---
Question has 1 comment(s)
Accepted answer has 1 comment(s)

--- Alice accepts Charlie's answer ---
--- Current Reputations ---
Alice: 4
Bob: -2
Charlie: 25

--- (C) Combined Search: Questions by 'Alice' with tag 'java' ---
  - Found: How to implement Observer Pattern?
```

</details>

---

## Concurrency and Thread Safety

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-stack-overflow#6-concurrency-and-thread-safety)

A post serializes votes and a question serializes answer acceptance. Changing a vote must account for its previous value before applying the reputation difference.

<details>
<summary>Concurrency snippets · read in context</summary>

```java
public synchronized void vote(User user, VoteType voteType) {
    String userId = user.getId();
    if (userId.equals(author.getId())) return;
    VoteType existing = voters.get(userId);
    if (existing == voteType) return;

    if (existing != null) {
        voteCount += existing == VoteType.UPVOTE ? -1 : 1;

    }
    voteCount += voteType == VoteType.UPVOTE ? 1 : -1;
    voters.put(userId, voteType);

}
```

```java
public class User {

    private final AtomicInteger reputation = new AtomicInteger(0);

    public void updateReputation(int change) {
        reputation.addAndGet(change);
    }

    public int getReputation() {
        return reputation.get();
    }
}
```

```java
public synchronized void acceptAnswer(Answer answer) {

    if (this.acceptedAnswer == null && this.answers.contains(answer)) {
        this.acceptedAnswer = answer;
        answer.setAccepted(true);
        notifyObservers(new Event(EventType.ACCEPT_ANSWER, answer.getAuthor(), answer));
    }
}
```

</details>

---

## Extensions

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-stack-overflow#7-extensions)

These are follow-up snippets from the lesson. They assume the surrounding classes and stay separate from the runnable demo.

<details>
<summary>Badges and Gamification</summary>

```java
class BadgeManager implements PostObserver {
    private final Map<String, Set<String>> earnedBadges = new ConcurrentHashMap<>();

    @Override
    public void onPostEvent(Event event) {
        User author = event.getTargetPost().getAuthor();
        if (event.getType() == EventType.ACCEPT_ANSWER) {
            grant(author, "First Accepted Answer");
        }
    }

    private void grant(User user, String badge) {
        earnedBadges.computeIfAbsent(user.getId(), k -> ConcurrentHashMap.newKeySet())
                    .add(badge);
    }
}
```

</details>

<details>
<summary>Full-Text Search Over Questions</summary>

```java
class IndexedSearchStrategy implements SearchStrategy {
    private final Map<String, Set<Question>> index = new HashMap<>();
    private final String keyword;

    public IndexedSearchStrategy(List<Question> allQuestions, String keyword) {
        this.keyword = keyword.toLowerCase();
        for (Question q : allQuestions) {
            for (String term : (q.getTitle() + " " + q.getBody()).toLowerCase().split("\\s+")) {
                index.computeIfAbsent(term, k -> new HashSet<>()).add(q);
            }
        }
    }

    @Override
    public List<Question> filter(List<Question> questions) {
        Set<Question> incoming = new HashSet<>(questions);
        return index.getOrDefault(keyword, Collections.emptySet()).stream()
                .filter(incoming::contains)
                .collect(Collectors.toList());
    }
}
```

</details>

<details>
<summary>Edit History and Version Control of Posts</summary>

```java
class PostRevision {
    private final String body;
    private final User editor;
    private final LocalDateTime editedAt;

    public PostRevision(String body, User editor) {
        this.body = body;
        this.editor = editor;
        this.editedAt = LocalDateTime.now();
    }

    public String getBody() { return body; }
}
```

</details>
