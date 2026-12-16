# Design Chat Application

> **Track** Low-Level Design · **Stack** Java 25 · **Key concepts** Message sequence, read cursors

Use the same room model for a direct conversation or a group, with paginated history and independent unread views.

← [Back to Low-Level Design](../../README.md)

## Design Overview

```mermaid
classDiagram
    direction TB
    class ChatApplicationDemo {
        +main()
    }
    class GroupChat {
        +invite()
        +remove()
    }
    class Chat {
        +send()
        +history()
        +readNew()
        +typing()
    }
    class ChatService {
        +between()
        +create()
    }
    class OneToOneChat
    class User
    class Message
    ChatApplicationDemo ..> GroupChat
    GroupChat --|> Chat
    Chat ..> Message
    ChatService ..> GroupChat
    ChatService ..> OneToOneChat
    ChatService ..> User
    OneToOneChat --|> Chat
```

### Rules and scope

Only members can send or read. A history page leaves the read position unchanged. Reading new messages advances the cursor and filters the reader’s own messages.

## Complexity and Trade-offs

Appending is amortized O(1). Each unread scan costs O(U) for U messages since the last read. The in-memory history grows for the lifetime of the room.

## Extensions

Read receipts, expiring typing signals, group administrators, member removal and paginated history.

Receipts derive from read cursors, so querying a message scans the current membership. A newly invited member starts at the current unread boundary.

## Concurrency and Thread Safety

Membership changes, message sequence allocation and read positions use one room monitor. Removing a member revokes reads and clears their typing status.

## Test Coverage

- **Behavior**  [`independentCursors`](./src/test/java/com/systemdesign/lld/chat/ChatRoomTest.java), [`membership`](./src/test/java/com/systemdesign/lld/chat/ChatRoomTest.java), [`historyDoesNotMarkRead`](./src/test/java/com/systemdesign/lld/chat/ChatRoomTest.java), [`removeUser`](./src/test/java/com/systemdesign/lld/chat/ChatRoomTest.java), [`typingExpiry`](./src/test/java/com/systemdesign/lld/chat/ChatRoomTest.java), [`sharedDirectConversation`](./src/test/java/com/systemdesign/lld/chat/ChatRoomTest.java)
- **Concurrency**  [`messageSequence`](./src/main/java/com/systemdesign/lld/chat/concurrency/ConcurrencyDemo.java)

## Project Layout

**Entry points**

- [`Chat.java`](./src/main/java/com/systemdesign/lld/chat/Chat.java)
- [`ChatApplicationDemo.java`](./src/main/java/com/systemdesign/lld/chat/ChatApplicationDemo.java)
- [`ChatService.java`](./src/main/java/com/systemdesign/lld/chat/ChatService.java)
- [`GroupChat.java`](./src/main/java/com/systemdesign/lld/chat/GroupChat.java)
- [`OneToOneChat.java`](./src/main/java/com/systemdesign/lld/chat/OneToOneChat.java)

**concurrency**

- [`ConcurrencyDemo.java`](./src/main/java/com/systemdesign/lld/chat/concurrency/ConcurrencyDemo.java)

**entities**

- [`Message.java`](./src/main/java/com/systemdesign/lld/chat/entities/Message.java)
- [`User.java`](./src/main/java/com/systemdesign/lld/chat/entities/User.java)

**tests**

- [`ChatRoomTest.java`](./src/test/java/com/systemdesign/lld/chat/ChatRoomTest.java)

## Quickstart

From the project directory, run these commands with JDK 25.

```bash
javac -Xlint:all -Werror -d out $(find src -name '*.java')
java -cp out com.systemdesign.lld.chat.ChatRoomTest
java -cp out com.systemdesign.lld.chat.ChatApplicationDemo
java -cp out com.systemdesign.lld.chat.concurrency.ConcurrencyDemo
```

### Verified Output

```text
  [PASS] independentCursors
  [PASS] membership
  [PASS] historyDoesNotMarkRead
  [PASS] removeUser
  [PASS] typingExpiry
  [PASS] messageSequence
  [PASS] sharedDirectConversation
Results: 7 passed, 0 failed
[B]
Verified messageSequence
```
