# Design LinkedIn

> **Track** Low-Level Design · **Stack** Java 25 · **Key Concepts** `Builder`, `Connections`, `Observer`, `Feed sorting`

`LinkedInSystem` coordinates membership and posts. `ConnectionService` handles invitations, `NewsFeedService` assembles posts and `SearchService` finds members. `MemberBuilder` assembles profile details.

← [Back to Low-Level Design](../../README.md) · [AlgoMaster · 3.3 Full Class Diagram](https://algomaster.io/learn/low-level-design/design-linkedin#3-3-full-class-diagram)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

---

## Interview Revision

**Walkthrough**  A member accepts the same pending invitation twice. Only the first acceptance establishes a connection. The second must not create another relationship or duplicate its notification.

**Trace the demo** · [LinkedInDemo](./src/main/java/com/systemdesign/lld/linkedin/LinkedInDemo.java)

Follow Charlie’s comment on Bob’s post through the notifications. The final search for `ali` resolves to Alice through member search.

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Why separate a connection from a profile?** | A profile describes one member. A connection links two members and has its own lifecycle, including pending, accepted and rejected decisions. |
| **How does feed sorting differ from search?** | `SearchService` selects matching content. `FeedSortingStrategy` orders eligible posts. `ChronologicalSortStrategy` can change without changing profile matching. |
| **What makes a skill endorsement different from a recommendation?** | An endorsement refers to a specific skill on another member’s profile. A recommendation stores an authored statement, so it needs separate attribution. |
| **What prevents duplicate job applications?** | Treat a member and a vacancy as the identity of an application. Concurrent submissions must create at most one application for that pair. |

---

## Design Overview

The diagram follows the course model. The [project layout](#project-layout) maps it to Java files.

```mermaid
classDiagram
    direction TB
    class ConnectionStatus {
        <<enumeration>>
        PENDING
        ACCEPTED
        REJECTED
    }

    class NotificationType {
        <<enumeration>>
        CONNECTION_REQUEST
        POST_LIKE
        POST_COMMENT
    }

    class NotificationObserver {
        <<interface>>
        +update(Notification notification) void
    }

    class Subject {
        <<abstract>>
        -List~NotificationObserver~ observers
        +addObserver(NotificationObserver observer) void
        +removeObserver(NotificationObserver observer) void
        +notifyObservers(Notification notification, NotificationObserver excluded) void
    }

    class FeedSortingStrategy {
        <<interface>>
        +sort(List~Post~ posts) List~Post~
    }

    class ChronologicalSortStrategy {
        +sort(List~Post~ posts) List~Post~
    }

    class Education {
        -String school
        -String degree
        -int startYear
        -int endYear
        +toString() String
    }

    class Experience {
        -String title
        -String company
        -LocalDate startDate
        -LocalDate endDate
        +toString() String
    }

    class Profile {
        -String summary
        -List~Experience~ experiences
        -List~Education~ educations
        +addExperience(Experience experience) void
        +addEducation(Education education) void
        +display() void
    }

    class Member {
        -String id
        -String name
        -String email
        -Profile profile
        -Set~Member~ connections
        -List~Notification~ notifications
        +addConnection(Member member) void
        +update(Notification notification) void
    }

    class MemberBuilder {
        -Profile profile
        +withSummary(String summary) MemberBuilder
        +addExperience(Experience experience) MemberBuilder
        +addEducation(Education education) MemberBuilder
        +build() Member
    }

    class Connection {
        -Member fromMember
        -Member toMember
        -ConnectionStatus status
        -LocalDateTime requestedAt
        -LocalDateTime acceptedAt
    }

    class Post {
        -String id
        -Member author
        -String content
        -LocalDateTime createdAt
        -List~Like~ likes
        -List~Comment~ comments
        +addLike(Member member) void
        +addComment(Member member, String text) void
    }

    class Like {
        -Member member
        -LocalDateTime createdAt
    }

    class Comment {
        -Member author
        -String text
        -LocalDateTime createdAt
    }

    class NewsFeed {
        -List~Post~ posts
        +display(FeedSortingStrategy strategy) void
    }

    class Notification {
        -String id
        -NotificationType type
        -String content
        -LocalDateTime createdAt
        -boolean isRead
        +markAsRead() void
    }

    class ConnectionService {
        -Map~String, Connection~ connectionRequests
        +sendRequest(Member from, Member to) String
        +acceptRequest(String requestId) void
        +rejectRequest(String requestId) void
    }

    class NewsFeedService {
        -Map#60;String, List#60;Post#62;#62; allPosts
        +addPost(Member member, Post post) void
        +getMemberPosts(Member member) List~Post~
        +displayFeedForMember(Member member, FeedSortingStrategy strategy) void
    }

    class SearchService {
        -Collection~Member~ members
        +searchByName(String name) List~Member~
    }

    class LinkedInSystem {
        -LinkedInSystem instance
        -Map~String, Member~ members
        -ConnectionService connectionService
        -NewsFeedService newsFeedService
        -SearchService searchService
        +getInstance() LinkedInSystem
        +registerMember(Member member) void
        +sendConnectionRequest(Member from, Member to) String
        +acceptConnectionRequest(String requestId) void
        +rejectConnectionRequest(String requestId) void
        +createPost(String memberId, String content) void
        +viewNewsFeed(String memberId) void
        +searchMemberByName(String name) List~Member~
    }

    NotificationObserver <|.. Member
    Subject <|-- Post
    FeedSortingStrategy <|.. ChronologicalSortStrategy
    Subject o--> NotificationObserver
    Member *-- Profile
    Member o--> Member : connections
    Member --> Notification
    MemberBuilder ..> Member
    Profile o--> Experience
    Profile o--> Education
    Connection --> Member
    Connection --> ConnectionStatus
    Post --> Member
    Post *-- Like
    Post *-- Comment
    Post ..> Notification
    Like --> Member
    Comment --> Member
    NewsFeed o--> Post
    NewsFeed ..> FeedSortingStrategy
    Notification --> NotificationType
    ConnectionService ..> Connection
    NewsFeedService o--> Post
    NewsFeedService ..> NewsFeed
    SearchService o--> Member
    LinkedInSystem *-- ConnectionService
    LinkedInSystem *-- NewsFeedService
    LinkedInSystem *-- SearchService
    LinkedInSystem o--> Member
    LinkedInSystem ..> ChronologicalSortStrategy
```

## Complexity Analysis

| Operation | Time | Extra space | Assumptions |
|---|---|---|---|
| Scan profiles | $O(M)$ | $O(K)$ | M members, K matches and fixed-size fields. |
| Sort a feed | $O(P \log P)$ | $O(P)$ | Sort P candidate posts in a separate list. |

---

## Project Layout

```text
design-linkedin/
├── README.md
└── src/
    ├── main/java/com/systemdesign/lld/linkedin/
    │   ├── enums/
    │   │   ├── ConnectionStatus.java           # PENDING, ACCEPTED, REJECTED
    │   │   └── NotificationType.java           # CONNECTION_REQUEST, POST_LIKE, POST_COMMENT
    │   ├── models/
    │   │   ├── Comment.java                    # author, text, createdAt
    │   │   ├── Connection.java                 # fromMember, toMember, status, requestedAt
    │   │   ├── Education.java                  # school, degree, startYear, endYear
    │   │   ├── Experience.java                 # title, company, startDate, endDate
    │   │   ├── Like.java                       # member, createdAt
    │   │   ├── Member.java                     # addConnection(), displayProfile()
    │   │   ├── NewsFeed.java                   # display()
    │   │   ├── Notification.java               # markAsRead()
    │   │   ├── Post.java                       # addLike(), addComment()
    │   │   └── Profile.java                    # addExperience(), addEducation()
    │   ├── observer/
    │   │   ├── NotificationObserver.java       # update()
    │   │   └── Subject.java                    # addObserver(), removeObserver()
    │   ├── services/
    │   │   ├── ConnectionService.java          # sendRequest(), acceptRequest()
    │   │   ├── NewsFeedService.java            # addPost(), displayFeedForMember()
    │   │   └── SearchService.java              # searchByName()
    │   ├── strategy/
    │   │   ├── ChronologicalSortStrategy.java  # FeedSortingStrategy · sort()
    │   │   └── FeedSortingStrategy.java        # sort()
    │   ├── LinkedInDemo.java                   # Run the course scenarios
    │   └── LinkedInSystem.java                 # registerMember(), sendConnectionRequest()
    └── test/java/com/systemdesign/lld/linkedin/
        └── LinkedInTest.java                   # Member registration and lookup
```

<details>
<summary>Browse source files</summary>

| Folder | Source files |
|---|---|
| `enums` | [ConnectionStatus.java](./src/main/java/com/systemdesign/lld/linkedin/enums/ConnectionStatus.java) · [NotificationType.java](./src/main/java/com/systemdesign/lld/linkedin/enums/NotificationType.java) |
| `models` | [Comment.java](./src/main/java/com/systemdesign/lld/linkedin/models/Comment.java) · [Connection.java](./src/main/java/com/systemdesign/lld/linkedin/models/Connection.java) · [Education.java](./src/main/java/com/systemdesign/lld/linkedin/models/Education.java) · [Experience.java](./src/main/java/com/systemdesign/lld/linkedin/models/Experience.java) · [Like.java](./src/main/java/com/systemdesign/lld/linkedin/models/Like.java) · [Member.java](./src/main/java/com/systemdesign/lld/linkedin/models/Member.java) · [NewsFeed.java](./src/main/java/com/systemdesign/lld/linkedin/models/NewsFeed.java) · [Notification.java](./src/main/java/com/systemdesign/lld/linkedin/models/Notification.java) · [Post.java](./src/main/java/com/systemdesign/lld/linkedin/models/Post.java) · [Profile.java](./src/main/java/com/systemdesign/lld/linkedin/models/Profile.java) |
| `observer` | [NotificationObserver.java](./src/main/java/com/systemdesign/lld/linkedin/observer/NotificationObserver.java) · [Subject.java](./src/main/java/com/systemdesign/lld/linkedin/observer/Subject.java) |
| `services` | [ConnectionService.java](./src/main/java/com/systemdesign/lld/linkedin/services/ConnectionService.java) · [NewsFeedService.java](./src/main/java/com/systemdesign/lld/linkedin/services/NewsFeedService.java) · [SearchService.java](./src/main/java/com/systemdesign/lld/linkedin/services/SearchService.java) |
| `strategy` | [ChronologicalSortStrategy.java](./src/main/java/com/systemdesign/lld/linkedin/strategy/ChronologicalSortStrategy.java) · [FeedSortingStrategy.java](./src/main/java/com/systemdesign/lld/linkedin/strategy/FeedSortingStrategy.java) |
| Main | [LinkedInDemo.java](./src/main/java/com/systemdesign/lld/linkedin/LinkedInDemo.java) · [LinkedInSystem.java](./src/main/java/com/systemdesign/lld/linkedin/LinkedInSystem.java) |
| Local test | [LinkedInTest.java](./src/test/java/com/systemdesign/lld/linkedin/LinkedInTest.java) |

</details>

---

## Quickstart

[Code Implementation](https://algomaster.io/learn/low-level-design/design-linkedin#4-code-implementation) · [Run and Test](https://algomaster.io/learn/low-level-design/design-linkedin#5-run-and-test)

The diagram calls the builder `MemberBuilder`. Use `Member.Builder` in the Java implementation.

From this folder, run the local check for **member registration and lookup** and then the course demo with JDK 25.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.lld.linkedin.LinkedInTest
java -cp "$classes" com.systemdesign.lld.linkedin.LinkedInDemo
```

<details>
<summary>Sample output from one run</summary>

```text
New member registered: Kai
Passed — Member registration and lookup

--- 1. Member Registration ---
New member registered: Alice
New member registered: Bob
New member registered: Charlie

--- Profile for Alice (alice@example.com) ---
  Summary: Senior Software Engineer with 10 years of experience.
  Experience:
    - Sr. Software Engineer at Google (2018-01-01 to Present)
    - Software Engineer at Microsoft (2014-06-01 to 2017-12-31)
  Education:
    - M.S. in Computer Science, Princeton University (2012 - 2014)
  Connections: 0

--- 2. Connection Management ---
Alice sent a connection request to Bob.
Notification pushed to Bob: Alice wants to connect with you. Request ID: b026b368-f9f9-4daf-978d-566a6bf2b54b
Alice sent a connection request to Charlie.
Notification pushed to Charlie: Alice wants to connect with you. Request ID: f84fdb2d-bebb-4615-983a-50ff0be8a6bc

--- Notifications for Bob ---
  - Alice wants to connect with you. Request ID: b026b368-f9f9-4daf-978d-566a6bf2b54b

Bob accepts Alice's request.
Bob accepted the connection request from Alice.
Alice and Bob are now connected.

Charlie rejects Alice's request.
Charlie rejected the connection request from Alice.

--- 3. Posting & News Feed ---

--- Profile for Bob (bob@example.com) ---
  Summary: Product Manager at Stripe.
  Experience:
    - Product Manager at Stripe (2020-02-01 to Present)
  Education:
    - B.S. in Business Analytics, MIT (2015 - 2019)
  Connections: 1
Bob created a new post.

--- News Feed for Alice ---
----------------------------------------
Post by: Bob (at 2026-12-28)
Content: Excited to share we've launched our new feature! #productmanagement
Likes: 0, Comments: 0
----------------------------------------

--- News Feed for Charlie ---
  Your news feed is empty.

--- 4. Post Interaction & Notifications ---
Notification pushed to Bob: Alice liked Bob's post.
Notification pushed to Bob: Alice commented on Bob's post: "This looks amazing! Great work!"
Notification pushed to Bob: Charlie commented on Bob's post: "Congrats on the launch!"
Notification pushed to Alice: Charlie commented on Bob's post: "Congrats on the launch!"

--- Notifications for Bob ---
  - Alice liked Bob's post.
  - Alice commented on Bob's post: "This looks amazing! Great work!"
  - Charlie commented on Bob's post: "Congrats on the launch!"

--- Notifications for Alice ---
  - Charlie commented on Bob's post: "Congrats on the launch!"

--- 5. Member Search ---
Search results for 'ali':
 - Alice
```

</details>

---

## Concurrency and Thread Safety

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-linkedin#6-concurrency-and-thread-safety)

A connection request can be accepted twice unless checking its status and adding both sides form one operation. Consider what a feed reader sees during the change.

<details>
<summary>Concurrency snippets · read in context</summary>

```java
public synchronized void acceptRequest(String requestId) {
    Connection request = connectionRequests.get(requestId);
    if (request != null && request.getStatus() == ConnectionStatus.PENDING) {
        request.setStatus(ConnectionStatus.ACCEPTED);
        Member from = request.getFromMember();
        Member to = request.getToMember();
        from.addConnection(to);
        to.addConnection(from);
        connectionRequests.remove(requestId);
    } else {
        System.out.println("Invalid or already handled request ID.");
    }
}
```

```java
private final List<Like> likes = Collections.synchronizedList(new ArrayList<>());

public void addLike(Member member) {
    synchronized (likes) {
        likes.add(new Like(member));
    }

    Notification notification = new Notification(NotificationType.POST_LIKE, member.getName() + " liked " + author.getName() + "'s post.");
    notifyObservers(notification, member);
}
```

```java
abstract class Subject {

    private final List<NotificationObserver> observers = new CopyOnWriteArrayList<>();

    public void addObserver(NotificationObserver observer) { if (!observers.contains(observer)) observers.add(observer); }
    public void removeObserver(NotificationObserver observer) { observers.remove(observer); }

    public void notifyObservers(Notification notification, NotificationObserver excluded) {
        for (NotificationObserver observer : observers) {
            if (observer != excluded) observer.update(notification);
        }
    }
}
```

</details>

---

## Extensions

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-linkedin#7-extensions)

These are follow-up snippets from the lesson. They assume the surrounding classes and stay separate from the runnable demo.

<details>
<summary>Skill Endorsements and Recommendations</summary>

```java
public class Skill {
    private final String name;
    private final List<Member> endorsers = new ArrayList<>();

    public Skill(String name) { this.name = name; }

    public void endorse(Member endorser) {
        if (!endorsers.contains(endorser)) {
            endorsers.add(endorser);
        }
    }
    public int getEndorsementCount() { return endorsers.size(); }
}

public class Recommendation {
    private final Member author;
    private final String text;
    private final LocalDateTime createdAt = LocalDateTime.now();

    public Recommendation(Member author, String text) {
        this.author = author;
        this.text = text;
    }
}
```

</details>

<details>
<summary>Direct Messaging</summary>

```java
public class Message {
    private final Member sender;
    private final String content;
    private final LocalDateTime sentAt = LocalDateTime.now();

    public Message(Member sender, String content) {
        this.sender = sender;
        this.content = content;
    }
}

public class MessagingService {
    private final Map<String, List<Message>> conversations = new ConcurrentHashMap<>();

    public void sendMessage(Member from, Member to, String content) {
        String key = conversationKey(from, to);
        conversations.computeIfAbsent(key, k -> Collections.synchronizedList(new ArrayList<>()))
                     .add(new Message(from, content));
        Notification n = new Notification(NotificationType.NEW_MESSAGE, from.getName() + " sent you a message.");
        to.update(n);
    }

    private String conversationKey(Member a, Member b) {
        return a.getId().compareTo(b.getId()) < 0 ? a.getId() + ":" + b.getId() : b.getId() + ":" + a.getId();
    }
}
```

</details>

<details>
<summary>Job Postings and Applications</summary>

```java
enum ApplicationStatus { SUBMITTED, UNDER_REVIEW, REJECTED, OFFERED }

public class JobPosting {
    private final String id = UUID.randomUUID().toString();
    private final String title;
    private final String company;
    public JobPosting(String title, String company) {
        this.title = title;
        this.company = company;
    }
    public String getId() { return id; }
}

public class JobApplication {
    private final Member applicant;
    private final JobPosting posting;
    private ApplicationStatus status = ApplicationStatus.SUBMITTED;
    public JobApplication(Member applicant, JobPosting posting) {
        this.applicant = applicant;
        this.posting = posting;
    }
    public void setStatus(ApplicationStatus status) { this.status = status; }
}

public class JobService {
    private final Map<String, JobPosting> postings = new ConcurrentHashMap<>();
    private final Map<String, List<JobApplication>> applicationsByPosting = new ConcurrentHashMap<>();

    public void postJob(JobPosting posting) { postings.put(posting.getId(), posting); }

    public void apply(Member applicant, String postingId) {
        JobPosting posting = postings.get(postingId);
        if (posting == null) return;
        applicationsByPosting
            .computeIfAbsent(postingId, k -> Collections.synchronizedList(new ArrayList<>()))
            .add(new JobApplication(applicant, posting));
    }
}
```

</details>

<details>
<summary>Profile and Post Search</summary>

```java
public List<Post> searchPosts(String keyword, Collection<Post> allPosts) {
    String needle = keyword.toLowerCase();
    List<Post> matches = new ArrayList<>();
    for (Post post : allPosts) {
        if (post.getContent().toLowerCase().contains(needle)) {
            matches.add(post);
        }
    }
    return matches;
}
```

</details>
