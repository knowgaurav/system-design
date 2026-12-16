# Design Chat Application

> **Track** Low-Level Design · **Stack** Java 25 · **Key Concepts** `Chat hierarchy`, `Membership`, `Message ordering`, `Read receipts`

`ChatService` creates conversations and routes messages. `Chat` stores participants and message history. `OneToOneChat` and `GroupChat` specialize naming and membership behavior.

← [Back to Low-Level Design](../../README.md) · [AlgoMaster · 3.3 Full Class Diagram](https://algomaster.io/learn/low-level-design/design-chat-application#3-3-full-class-diagram)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

---

## Interview Revision

**Walkthrough**  Two users send messages at the same time. Append both in one consistent conversation order. Reading an older page should leave the latest read position unchanged.

**Trace the demo** · [ChatApplicationDemo](./src/main/java/com/systemdesign/lld/chat/ChatApplicationDemo.java)

Compare the direct reply from Bob with Charlie’s message to Project Team. Alice and Bob each receive the group notification. Charlie is the sender.

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Why pass a viewer to the chat name operation?** | In a direct conversation each participant sees the other person’s name. A group has one shared name. |
| **Where do you check permission to send?** | Verify current membership together with appending the message. A removal racing with a send must have a defined order. |
| **What separates typing indicators from read receipts?** | Typing expires after inactivity. A read receipt records how far a participant has read and should move forward as new messages are consumed. |
| **Who can change a group’s membership?** | Validate the acting member’s admin role within the same membership update. A removed member must lose the ability to send new messages. |

---

## Design Overview

The diagram follows the course model. The [project layout](#project-layout) maps it to Java files.

```mermaid
classDiagram
    direction TB
    class ChatService {
        -Map~String, User~ users
        -Map~String, Chat~ chats
        +createUser(String name) User
        +createOneToOneChat(String userId1, String userId2) Chat
        +createGroupChat(String name, List~String~ memberIds) Chat
        +sendMessage(String senderId, String chatId, String content) void
        +printChatHistory(String chatId) List~Message~
        +getUserChats(String userId) List~Chat~
    }

    class Chat {
        <<abstract>>
        #String id
        #List~User~ members
        #List~Message~ messages
        +addMessage(Message message) void
        +getName(User perspectiveUser) String
    }

    class OneToOneChat {
        +OneToOneChat(User user1, User user2)
        +getName(User perspectiveUser) String
    }

    class GroupChat {
        -String groupName
        +GroupChat(String groupName, List~User~ initialMembers)
        +addMember(User user) void
        +removeMember(User user) void
        +getName(User perspectiveUser) String
    }

    class User {
        -String id
        -String name
        +User(String name)
        +onMessageReceived(Message message, Chat chatContext) void
        +equals(Object o) boolean
        +hashCode() int
        +toString() String
    }

    class Message {
        -String id
        -User sender
        -String content
        -LocalDateTime timestamp
        +Message(User sender, String content)
        +toString() String
    }

    Chat <|-- OneToOneChat
    Chat <|-- GroupChat
    Chat o--> User : members
    Chat *-- Message : messages
    Message --> User : sender
    ChatService o--> User : users
    ChatService o--> Chat : chats
    ChatService ..> OneToOneChat : creates
    ChatService ..> GroupChat : creates
    ChatService ..> Message : creates
```

## Complexity Analysis

| Operation | Time | Extra space | Assumptions |
|---|---|---|---|
| Append a message | $O(1)$ | $O(1)$ | Amortized list append after membership validation. |
| Read a history page | $O(K)$ | $O(K)$ | Copy K consecutive messages from an indexed list. |

---

## Project Layout

```text
design-chat-application/
├── README.md
└── src/
    ├── main/java/com/systemdesign/lld/chat/
    │   ├── entities/
    │   │   ├── Message.java          # id, sender, content, timestamp
    │   │   └── User.java             # onMessageReceived()
    │   ├── Chat.java                 # addMessage()
    │   ├── ChatApplicationDemo.java  # Run the course scenarios
    │   ├── ChatService.java          # createUser(), createOneToOneChat()
    │   ├── GroupChat.java            # addMember(), removeMember()
    │   └── OneToOneChat.java         # Direct conversation between two users
    └── test/java/com/systemdesign/lld/chat/
        └── ChatRoomTest.java         # Direct message history
```

<details>
<summary>Browse source files</summary>

| Folder | Source files |
|---|---|
| `entities` | [Message.java](./src/main/java/com/systemdesign/lld/chat/entities/Message.java) · [User.java](./src/main/java/com/systemdesign/lld/chat/entities/User.java) |
| Main | [Chat.java](./src/main/java/com/systemdesign/lld/chat/Chat.java) · [ChatApplicationDemo.java](./src/main/java/com/systemdesign/lld/chat/ChatApplicationDemo.java) · [ChatService.java](./src/main/java/com/systemdesign/lld/chat/ChatService.java) · [GroupChat.java](./src/main/java/com/systemdesign/lld/chat/GroupChat.java) · [OneToOneChat.java](./src/main/java/com/systemdesign/lld/chat/OneToOneChat.java) |
| Local test | [ChatRoomTest.java](./src/test/java/com/systemdesign/lld/chat/ChatRoomTest.java) |

</details>

---

## Quickstart

[Code Implementation](https://algomaster.io/learn/low-level-design/design-chat-application#4-code-implementation) · [Run and Test](https://algomaster.io/learn/low-level-design/design-chat-application#5-run-and-test)

From this folder, run the local check for **direct message history** and then the course demo with JDK 25.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.lld.chat.ChatRoomTest
java -cp "$classes" com.systemdesign.lld.chat.ChatApplicationDemo
```

<details>
<summary>Sample output from one run</summary>

```text
[Notification for B in chat 'A'] A: Welcome
Passed — Direct message history

--- Users registered in the system ---

--- Starting one-on-one chat between Alice and Bob ---
Alice sends a message...
[Notification for Bob in chat 'Alice'] Alice: Hi Bob, how are you?

Bob sends a reply...
[Notification for Alice in chat 'Bob'] Bob: I'm good, Alice! Thanks for asking.

--- Starting a group chat for a 'Project Team' ---
Charlie sends a message to the group...
[Notification for Alice in chat 'Project Team'] Charlie: Hey team, when is our deadline?
[Notification for Bob in chat 'Project Team'] Charlie: Hey team, when is our deadline?

Alice replies to the group...
[Notification for Bob in chat 'Project Team'] Alice: It's next Friday. Let's sync up tomorrow.
[Notification for Charlie in chat 'Project Team'] Alice: It's next Friday. Let's sync up tomorrow.

--- Fetching Chat Histories ---

History for chat 'Bob':
Alice: Hi Bob, how are you?
Bob: I'm good, Alice! Thanks for asking.

History for chat 'Project Team':
Charlie: Hey team, when is our deadline?
Alice: It's next Friday. Let's sync up tomorrow.

--- Fetching all of Alice's chats ---
Chat: Bob
Chat: Project Team
```

</details>

---

## Concurrency and Thread Safety

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-chat-application#6-concurrency-and-thread-safety)

Copy-on-write lists allow readers to traverse a stable view. Checking membership and appending a message are separate operations, so a concurrent removal can intervene.

<details>
<summary>Concurrency snippets · read in context</summary>

```java
abstract class Chat {

    protected final List<Message> messages = new CopyOnWriteArrayList<>();

    public void addMessage(Message message) {
        this.messages.add(message);
    }
}
```

```java
public List<User> getMembers() {
    return List.copyOf(members);
}

for (User member : chat.getMembers()) {
    if (!member.equals(sender)) {
        member.onMessageReceived(message, chat);
    }
}
```

</details>

---

## Extensions

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-chat-application#7-extensions)

These are follow-up snippets from the lesson. They assume the surrounding classes and stay separate from the runnable demo.

<details>
<summary>Read Receipts</summary>

```java
class MessageStatus {
    private final String messageId;
    private final Map<String, LocalDateTime> readBy = new ConcurrentHashMap<>();

    public MessageStatus(String messageId) {
        this.messageId = messageId;
    }

    public void markRead(User reader) {
        readBy.putIfAbsent(reader.getId(), LocalDateTime.now());
    }

    public Set<String> getReaders() {
        return readBy.keySet();
    }
}
```

</details>

<details>
<summary>Typing Indicators</summary>

```java
public void setTyping(String senderId, String chatId) {
    User sender = users.get(senderId);
    Chat chat = chats.get(chatId);
    if (chat == null || !chat.getMembers().contains(sender)) {
        return;
    }
    for (User member : chat.getMembers()) {
        if (!member.equals(sender)) {
            member.onTypingStarted(sender, chat);
        }
    }
}
```

</details>

<details>
<summary>Group Admin Roles</summary>

```java
class GroupChat extends Chat {
    private final Set<String> adminIds = ConcurrentHashMap.newKeySet();

    public void addMember(User actingUser, User newUser) {
        if (!adminIds.contains(actingUser.getId())) {
            throw new SecurityException(actingUser.getName() + " is not an admin");
        }
        if (!members.contains(newUser)) {
            members.add(newUser);
        }
    }

    public void promoteToAdmin(User actingUser, User target) {
        if (!adminIds.contains(actingUser.getId())) {
            throw new SecurityException("Only admins can promote members");
        }
        adminIds.add(target.getId());
    }
}
```

</details>

<details>
<summary>Message History Pagination</summary>

```java
public List<Message> getMessagePage(String chatId, int offset, int pageSize) {
    Chat chat = chats.get(chatId);
    if (chat == null) {
        return List.of();
    }
    List<Message> all = chat.getMessages();
    int end = all.size() - offset;
    int start = Math.max(0, end - pageSize);
    if (end <= 0) {
        return List.of();
    }
    return all.subList(start, end);
}
```

</details>
