# Design Social Network

> **Track** Low-Level Design · **Stack** Java 25 · **Key Concepts** `Facade`, `Repositories`, `Feed Strategy`, `Observer`

`SocialNetworkFacade` coordinates users, posts and feeds. `CommentableEntity` gives posts and comments common interaction rules. `NewsFeedGenerationStrategy` determines how visible posts are ordered.

← [Back to Low-Level Design](../../README.md) · [AlgoMaster · 3.3 Full Class Diagram](https://algomaster.io/learn/low-level-design/design-social-network#3-3-full-class-diagram)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

---

## Interview Revision

**Walkthrough**  A member shares a friends-only post and a friend likes it twice. The post should have one like from that friend. A stranger should never see it just because it ranks highly.

**Trace the demo** · [SocialNetworkDemo](./src/main/java/com/systemdesign/lld/socialnetwork/SocialNetworkDemo.java)

Alice and Charlie each connect to Bob. A post by Bob reaches both friends. A post by Alice reaches Bob without treating his friends as her direct connections.

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Why store likes in a set?** | Membership represents one user’s reaction. A duplicate insert leaves the count unchanged. |
| **Where should privacy be enforced?** | Filter candidates by audience and relationships before ranking or applying the page limit. A ranked feed must obey the same visibility rules as a chronological one. |
| **How do you accept a friendship safely?** | Validate the pending invitation and update both users together. A simultaneous acceptance must leave one symmetric relationship. |
| **How do groups affect a ranked feed?** | Resolve group membership and the post’s audience first. Apply ranking to those candidates so a high score cannot expose a private group post. |

---

## Design Overview

The diagram follows the course model. The [project layout](#project-layout) maps it to Java files.

```mermaid
classDiagram
    direction TB
    class User {
        -String id
        -String name
        -String email
        -Set~User~ friends
        -List~Post~ posts
        +addFriend(User friend) void
        +addPost(Post post) void
    }

    class CommentableEntity {
        <<abstract>>
        #String id
        #User author
        #String content
        #LocalDateTime timestamp
        -Set~User~ likes
        #List~Comment~ comments
        +addLike(User user) void
        +addComment(Comment comment) void
    }

    class Post {
        +Post(User author, String content)
    }

    class Comment {
        +getReplies() List~Comment~
    }

    class UserRepository {
        -UserRepository INSTANCE
        -Map~String, User~ users
        +getInstance() UserRepository
        +save(User user) void
        +findById(String id) User
    }

    class PostRepository {
        -PostRepository INSTANCE
        -Map~String, Post~ posts
        +getInstance() PostRepository
        +save(Post post) void
        +findById(String id) Post
    }

    class PostObserver {
        <<interface>>
        +onPostCreated(Post post) void
        +onLike(Post post, User user) void
        +onComment(Post post, Comment comment) void
    }

    class UserNotifier {
        +onPostCreated(Post post) void
        +onLike(Post post, User user) void
        +onComment(Post post, Comment comment) void
    }

    class NewsFeedGenerationStrategy {
        <<interface>>
        +generateFeed(User user) List~Post~
    }

    class ChronologicalStrategy {
        +generateFeed(User user) List~Post~
    }

    class UserService {
        -UserRepository userRepository
        +UserService(UserRepository userRepository)
        +createUser(String name, String email) User
        +addFriend(String userId1, String userId2) void
        +getUserById(String userId) User
    }

    class PostService {
        -PostRepository postRepository
        -List~PostObserver~ observers
        +PostService(PostRepository postRepository)
        +addObserver(PostObserver observer) void
        +createPost(User author, String content) Post
        +likePost(User user, String postId) void
        +addComment(User author, String commentableId, String content) void
    }

    class NewsFeedService {
        -NewsFeedGenerationStrategy strategy
        +setStrategy(NewsFeedGenerationStrategy strategy) void
        +getNewsFeed(User user) List~Post~
    }

    class SocialNetworkFacade {
        -UserService userService
        -PostService postService
        -NewsFeedService newsFeedService
        +createUser(String name, String email) User
        +addFriend(String userId1, String userId2) void
        +createPost(String authorId, String content) Post
        +addComment(String userId, String postId, String content) void
        +likePost(String userId, String postId) void
        +getNewsFeed(String userId) List~Post~
    }

    CommentableEntity <|-- Post
    CommentableEntity <|-- Comment
    PostObserver <|.. UserNotifier
    NewsFeedGenerationStrategy <|.. ChronologicalStrategy
    User o--> User : friends
    User o--> Post : posts
    CommentableEntity --> User : author
    CommentableEntity o--> User : likes
    CommentableEntity o--> Comment : comments
    UserService --> UserRepository : uses
    PostService --> PostRepository : uses
    PostService o--> PostObserver : notifies
    NewsFeedService o--> NewsFeedGenerationStrategy : uses
    SocialNetworkFacade --> UserService : uses
    SocialNetworkFacade --> PostService : uses
    SocialNetworkFacade --> NewsFeedService : uses
    UserRepository o--> User : stores
    PostRepository o--> Post : stores
```

## Complexity Analysis

| Operation | Time | Extra space | Assumptions |
|---|---|---|---|
| Record a like | $O(1)$ | $O(1)$ | Expected insertion into a hash set. |
| Order a feed | $O(P \log P)$ | $O(P)$ | Sort a snapshot of P visible posts chronologically. |

---

## Project Layout

```text
design-social-network/
├── README.md
└── src/
    ├── main/java/com/systemdesign/lld/socialnetwork/
    │   ├── entities/
    │   │   ├── Comment.java                     # Specializes CommentableEntity
    │   │   ├── CommentableEntity.java           # addLike(), addComment()
    │   │   ├── Post.java                        # Specializes CommentableEntity
    │   │   └── User.java                        # addFriend(), addPost()
    │   ├── observer/
    │   │   ├── PostObserver.java                # onPostCreated(), onLike()
    │   │   └── UserNotifier.java                # onPostCreated(), onLike()
    │   ├── repositories/
    │   │   ├── PostRepository.java              # save(), findById()
    │   │   └── UserRepository.java              # save(), findById()
    │   ├── services/
    │   │   ├── NewsFeedService.java             # strategy
    │   │   ├── PostService.java                 # addObserver(), createPost()
    │   │   └── UserService.java                 # createUser(), addFriend()
    │   ├── strategy/
    │   │   ├── ChronologicalStrategy.java       # NewsFeedGenerationStrategy · generateFeed()
    │   │   └── NewsFeedGenerationStrategy.java  # generateFeed()
    │   ├── SocialNetworkDemo.java               # Run the course scenarios
    │   └── SocialNetworkFacade.java             # createUser(), addFriend()
    └── test/java/com/systemdesign/lld/socialnetwork/
        └── SocialNetworkTest.java               # Friend posts in the feed
```

<details>
<summary>Browse source files</summary>

| Folder | Source files |
|---|---|
| `entities` | [Comment.java](./src/main/java/com/systemdesign/lld/socialnetwork/entities/Comment.java) · [CommentableEntity.java](./src/main/java/com/systemdesign/lld/socialnetwork/entities/CommentableEntity.java) · [Post.java](./src/main/java/com/systemdesign/lld/socialnetwork/entities/Post.java) · [User.java](./src/main/java/com/systemdesign/lld/socialnetwork/entities/User.java) |
| `observer` | [PostObserver.java](./src/main/java/com/systemdesign/lld/socialnetwork/observer/PostObserver.java) · [UserNotifier.java](./src/main/java/com/systemdesign/lld/socialnetwork/observer/UserNotifier.java) |
| `repositories` | [PostRepository.java](./src/main/java/com/systemdesign/lld/socialnetwork/repositories/PostRepository.java) · [UserRepository.java](./src/main/java/com/systemdesign/lld/socialnetwork/repositories/UserRepository.java) |
| `services` | [NewsFeedService.java](./src/main/java/com/systemdesign/lld/socialnetwork/services/NewsFeedService.java) · [PostService.java](./src/main/java/com/systemdesign/lld/socialnetwork/services/PostService.java) · [UserService.java](./src/main/java/com/systemdesign/lld/socialnetwork/services/UserService.java) |
| `strategy` | [ChronologicalStrategy.java](./src/main/java/com/systemdesign/lld/socialnetwork/strategy/ChronologicalStrategy.java) · [NewsFeedGenerationStrategy.java](./src/main/java/com/systemdesign/lld/socialnetwork/strategy/NewsFeedGenerationStrategy.java) |
| Main | [SocialNetworkDemo.java](./src/main/java/com/systemdesign/lld/socialnetwork/SocialNetworkDemo.java) · [SocialNetworkFacade.java](./src/main/java/com/systemdesign/lld/socialnetwork/SocialNetworkFacade.java) |
| Local test | [SocialNetworkTest.java](./src/test/java/com/systemdesign/lld/socialnetwork/SocialNetworkTest.java) |

</details>

---

## Quickstart

[Code Implementation](https://algomaster.io/learn/low-level-design/design-social-network#4-code-implementation) · [Run and Test](https://algomaster.io/learn/low-level-design/design-social-network#5-run-and-test)

From this folder, run the local check for **friend posts in the feed** and then the course demo with JDK 25.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.lld.socialnetwork.SocialNetworkTest
java -cp "$classes" com.systemdesign.lld.socialnetwork.SocialNetworkDemo
```

<details>
<summary>Sample output from one run</summary>

```text
Notification for B: A created a new post: Hello
Passed — Friend posts in the feed

----------- 1. Creating Users -----------
Created users: Alice, Bob, Charlie

----------- 2. Building Friendships -----------
Alice and Bob are now friends.
Bob and Charlie are now friends.

----------- 3. Users Create Posts -----------
Notification for Bob: Alice created a new post: Hello from Alice!
Notification for Charlie: Bob created a new post: It's a beautiful day!
Notification for Alice: Bob created a new post: It's a beautiful day!
Notification for Bob: Charlie created a new post: Thinking about design patterns.

----------- 4. Users Interact with Posts -----------
Notification for Alice: Bob commented on your post
Notification for Alice: Charlie liked your post

----------- 5. Viewing News Feeds (Strategy Pattern) -----------

--- Alice's News Feed (should see Bob's post) ---
  Post by Bob
    "It's a beautiful day!"
    Likes: 0, Comments: 0

--- Bob's News Feed (should see Alice's, and Charlie's post) ---
  Post by Charlie
    "Thinking about design patterns."
    Likes: 0, Comments: 0
  Post by Alice
    "Hello from Alice!"
    Likes: 1, Comments: 1

--- Charlie's News Feed (should see Bob's post) ---
  Post by Bob
    "It's a beautiful day!"
    Likes: 0, Comments: 0
```

</details>

---

## Concurrency and Thread Safety

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-social-network#6-concurrency-and-thread-safety)

Concurrent maps protect repository entries. Accepting a friend request updates both profiles. A reader can observe a one-sided friendship if those updates are split.

<details>
<summary>Concurrency snippets · read in context</summary>

```java
private final Set<User> likes = ConcurrentHashMap.newKeySet();

public synchronized void addLike(User user) {
    likes.add(user);
}

public synchronized int getLikeCount() {
    return likes.size();
}
```

```java
public void addFriend(String userId1, String userId2) {
    User user1 = userRepository.findById(userId1);
    User user2 = userRepository.findById(userId2);

    User first = userId1.compareTo(userId2) < 0 ? user1 : user2;
    User second = first == user1 ? user2 : user1;
    synchronized (first) {
        synchronized (second) {
            user1.addFriend(user2);
            user2.addFriend(user1);
        }
    }
}
```

```java
private final List<Post> posts = new ArrayList<>();

public synchronized void addPost(Post post) {
    posts.add(post);
}

public synchronized List<Post> getPosts() {
    return new ArrayList<>(posts);
}
```

</details>

---

## Extensions

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-social-network#7-extensions)

These are follow-up snippets from the lesson. They assume the surrounding classes and stay separate from the runnable demo.

<details>
<summary>Groups and Pages</summary>

```java
class Group {
    private final String id;
    private final String name;
    private final Set<User> members = ConcurrentHashMap.newKeySet();
    private final List<Post> posts = new CopyOnWriteArrayList<>();

    public Group(String name) {
        this.id = UUID.randomUUID().toString();
        this.name = name;
    }

    public void addMember(User user) { members.add(user); }
    public void addPost(Post post) { posts.add(post); }
    public Set<User> getMembers() { return members; }
    public List<Post> getPosts() { return posts; }
}
```

</details>

<details>
<summary>Per-Post Privacy Settings</summary>

```java
enum Visibility { PUBLIC, FRIENDS, CUSTOM }

public boolean isVisibleTo(User viewer) {
    switch (visibility) {
        case PUBLIC:  return true;
        case FRIENDS: return author.getFriends().contains(viewer) || viewer.equals(author);
        case CUSTOM:  return allowedViewers.contains(viewer) || viewer.equals(author);
        default:      return false;
    }
}
```

</details>

<details>
<summary>Ranked News Feed</summary>

```java
class RankedStrategy implements NewsFeedGenerationStrategy {
    public List<Post> generateFeed(User user) {
        List<Post> candidates = new ArrayList<>();
        for (User friend : user.getFriends()) {
            candidates.addAll(friend.getPosts());
        }
        candidates.sort(Comparator.comparingDouble(this::score).reversed());
        return candidates;
    }

    private double score(Post post) {
        long ageHours = Duration.between(post.getTimestamp(), LocalDateTime.now()).toHours();
        double recency = 1.0 / (1 + ageHours);
        double engagement = post.getLikes().size() + 2.0 * post.getComments().size();
        return recency * 10 + engagement;
    }
}
```

</details>
