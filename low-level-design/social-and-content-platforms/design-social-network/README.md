# Design Social Network

> **Track** Low-Level Design · **Stack** Java 25 · **Key concepts** Directed follows, pull feed

Publish posts, follow authors and read a reverse chronological feed with unique like counts.

← [Back to Low-Level Design](../../README.md)

## Design Overview

```mermaid
classDiagram
    direction TB
    class SocialNetworkDemo {
        +main()
    }
    class SocialNetworkFacade {
        +follow()
        +unfollow()
        +publish()
        +like()
    }
    class Post
    class PostService {
        +observe()
        +add()
        +comments()
    }
    class UserNotifier {
        +onEvent()
    }
    class Comment
    class UserService {
        +invite()
        +accept()
        +connected()
    }
    class PostRepository {
        +append()
        +read()
    }
    SocialNetworkDemo ..> SocialNetworkFacade
    SocialNetworkFacade ..> Post
    SocialNetworkFacade ..> UserService
    PostService ..> Post
    PostService ..> Comment
    PostService ..> PostRepository
    UserNotifier ..> Post
    PostRepository ..> Comment
```

### Rules and scope

Readers see their own posts and posts from current follows. Unfollowing removes that author from future reads. The limit is applied after visibility filtering.

## Complexity and Trade-offs

Publishing costs O(log P) for P posts. Building a sparse feed can scan all P posts. This keeps writes independent of follower count.

## Extensions

Group membership, public pages, private posts, mutual friendships and ranked feeds.

Privacy is checked before ranking or limiting results. Ranking all visible posts takes O(P log P) time.

## Concurrency and Thread Safety

Mutual friendship updates and feed snapshots use one network lock. Ranking sees a consistent like count. A user can like a post only once.

## Test Coverage

- **Behavior**  [`timeline`](./src/test/java/com/systemdesign/lld/socialnetwork/SocialNetworkTest.java), [`uniqueLikes`](./src/test/java/com/systemdesign/lld/socialnetwork/SocialNetworkTest.java), [`boundedFeed`](./src/test/java/com/systemdesign/lld/socialnetwork/SocialNetworkTest.java), [`privacy`](./src/test/java/com/systemdesign/lld/socialnetwork/SocialNetworkTest.java), [`group`](./src/test/java/com/systemdesign/lld/socialnetwork/SocialNetworkTest.java), [`commentNotification`](./src/test/java/com/systemdesign/lld/socialnetwork/SocialNetworkTest.java)
- **Concurrency**  [`concurrentLikes`](./src/main/java/com/systemdesign/lld/socialnetwork/concurrency/ConcurrencyDemo.java)

## Project Layout

**Entry points**

- [`SocialNetworkDemo.java`](./src/main/java/com/systemdesign/lld/socialnetwork/SocialNetworkDemo.java)
- [`SocialNetworkFacade.java`](./src/main/java/com/systemdesign/lld/socialnetwork/SocialNetworkFacade.java)

**concurrency**

- [`ConcurrencyDemo.java`](./src/main/java/com/systemdesign/lld/socialnetwork/concurrency/ConcurrencyDemo.java)

**entities**

- [`Comment.java`](./src/main/java/com/systemdesign/lld/socialnetwork/entities/Comment.java)
- [`CommentableEntity.java`](./src/main/java/com/systemdesign/lld/socialnetwork/entities/CommentableEntity.java)
- [`Post.java`](./src/main/java/com/systemdesign/lld/socialnetwork/entities/Post.java)
- [`User.java`](./src/main/java/com/systemdesign/lld/socialnetwork/entities/User.java)

**observer**

- [`PostObserver.java`](./src/main/java/com/systemdesign/lld/socialnetwork/observer/PostObserver.java)
- [`UserNotifier.java`](./src/main/java/com/systemdesign/lld/socialnetwork/observer/UserNotifier.java)

**repositories**

- [`PostRepository.java`](./src/main/java/com/systemdesign/lld/socialnetwork/repositories/PostRepository.java)
- [`UserRepository.java`](./src/main/java/com/systemdesign/lld/socialnetwork/repositories/UserRepository.java)

**services**

- [`NewsFeedService.java`](./src/main/java/com/systemdesign/lld/socialnetwork/services/NewsFeedService.java)
- [`PostService.java`](./src/main/java/com/systemdesign/lld/socialnetwork/services/PostService.java)
- [`UserService.java`](./src/main/java/com/systemdesign/lld/socialnetwork/services/UserService.java)

**strategy**

- [`ChronologicalStrategy.java`](./src/main/java/com/systemdesign/lld/socialnetwork/strategy/ChronologicalStrategy.java)
- [`NewsFeedGenerationStrategy.java`](./src/main/java/com/systemdesign/lld/socialnetwork/strategy/NewsFeedGenerationStrategy.java)

**tests**

- [`SocialNetworkTest.java`](./src/test/java/com/systemdesign/lld/socialnetwork/SocialNetworkTest.java)

## Quickstart

From the project directory, run these commands with JDK 25.

```bash
javac -Xlint:all -Werror -d out $(find src -name '*.java')
java -cp out com.systemdesign.lld.socialnetwork.SocialNetworkTest
java -cp out com.systemdesign.lld.socialnetwork.SocialNetworkDemo
java -cp out com.systemdesign.lld.socialnetwork.concurrency.ConcurrencyDemo
```

### Verified Output

```text
  [PASS] timeline
  [PASS] uniqueLikes
  [PASS] boundedFeed
  [PASS] privacy
  [PASS] group
  [PASS] concurrentLikes
  [PASS] commentNotification
Results: 7 passed, 0 failed
[Post[id=2, author=News, text=New event, likes=0], Post[id=1, author=A, text=Meet at noon, likes=0]]
Verified concurrentLikes
```
