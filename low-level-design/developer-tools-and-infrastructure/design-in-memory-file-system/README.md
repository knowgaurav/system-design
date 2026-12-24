# Design In Memory File System

> **Track** Low-Level Design · **Stack** Java 25 · **Key Concepts** `Composite`, `Command`, `Listing Strategy`, `Path traversal`

`Directory` and `File` implement `FileSystemNode`. `FileSystem` owns navigation and tree updates. `Shell` parses input into `Command` objects, while `ListingStrategy` determines how to display a directory.

← [Back to Low-Level Design](../../README.md) · [AlgoMaster · 3.3 Full Class Diagram](https://algomaster.io/learn/low-level-design/design-in-memory-file-system#3-3-full-class-diagram)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

---

## Interview Revision

**Walkthrough**  Create a directory, enter it and write a file. A second creation with the same name must respect the existing child. Switching to a detailed listing changes the output without mutating the file.

**Trace the demo** · [FileSystemDemo](./src/main/java/com/systemdesign/lld/filesystem/FileSystemDemo.java)

Start at the root, create `/home/user`, then create `file1.txt` below it. Listing `/home` shows its direct child `user`.

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Why use one namespace for files and directories?** | A parent maps a name to one `FileSystemNode`. A file and a directory cannot both occupy the same path. |
| **Where does a new shell command belong?** | Implement `Command` and delegate file operations to `FileSystem`. The shell should not duplicate traversal, ownership or permission checks. |
| **What makes a directory move unsafe?** | A move into the directory’s own descendants creates a cycle. Validate ancestry and the destination before removing the original entry, then update both parents atomically. |
| **Why can recursive search fail to terminate?** | A symbolic link can lead back to an ancestor. Skip link traversal or track visited targets, and check permissions on the resolved destination. |

---

## Design Overview

The diagram follows the course model. The [project layout](#project-layout) maps it to Java files.

```mermaid
classDiagram
    direction TB
    class FileSystemNode {
        <<abstract>>
        #String name
        #Directory parent
        #Instant createdTime
        +getPath() String
    }

    class File {
        -String content
    }

    class Directory {
        -Map~String, FileSystemNode~ children
        +addChild(FileSystemNode node) void
    }

    class FileSystem {
        -FileSystem instance
        -Directory root
        -Directory currentDirectory
        +getInstance() FileSystem
        +createDirectory(String path) void
        +createFile(String path) void
        +changeDirectory(String path) void
        +listContents(ListingStrategy strategy) void
        +listContents(String path, ListingStrategy strategy) void
        +getWorkingDirectory() String
        +writeToFile(String path, String content) void
        +readFile(String path) String
    }

    class Shell {
        -FileSystem fs
        +executeCommand(String input) void
    }

    class Command {
        <<interface>>
        +execute() void
    }

    class MkdirCommand {
        -FileSystem fs
        -String path
        +execute() void
    }

    class TouchCommand {
        -FileSystem fs
        -String path
        +execute() void
    }

    class CdCommand {
        -FileSystem fs
        -String path
        +execute() void
    }

    class LsCommand {
        -FileSystem fs
        -String path
        -ListingStrategy strategy
        +execute() void
    }

    class PwdCommand {
        -FileSystem fs
        +execute() void
    }

    class CatCommand {
        -FileSystem fs
        -String path
        +execute() void
    }

    class EchoCommand {
        -FileSystem fs
        -String content
        -String filePath
        +execute() void
    }

    class ListingStrategy {
        <<interface>>
        +List(Directory directory) void
    }

    class SimpleListingStrategy {
        +List(Directory directory) void
    }

    class DetailedListingStrategy {
        +List(Directory directory) void
    }

    FileSystemNode <|-- File
    FileSystemNode <|-- Directory
    Directory o--> FileSystemNode : children
    FileSystem *--> Directory : root
    Command <|.. MkdirCommand
    Command <|.. TouchCommand
    Command <|.. CdCommand
    Command <|.. LsCommand
    Command <|.. PwdCommand
    Command <|.. CatCommand
    Command <|.. EchoCommand
    ListingStrategy <|.. SimpleListingStrategy
    ListingStrategy <|.. DetailedListingStrategy
    LsCommand o--> ListingStrategy
    Shell --> FileSystem
    Shell ..> Command : creates
    MkdirCommand --> FileSystem
    TouchCommand --> FileSystem
    CdCommand --> FileSystem
    LsCommand --> FileSystem
    PwdCommand --> FileSystem
    CatCommand --> FileSystem
    EchoCommand --> FileSystem
```

## Complexity Analysis

| Operation | Time | Extra space | Assumptions |
|---|---|---|---|
| Resolve a path | $O(D)$ | $O(1)$ | D pre-parsed components with expected hash-map child lookups. |
| List a directory | $O(K)$ | $O(K)$ | Produce K entries before any optional sorting. |
| Search a tree | $O(N)$ | $O(H)$ | Depth-first visit to N nodes of height H, excluding results and link traversal. |

---

## Project Layout

```text
design-in-memory-file-system/
├── README.md
└── src/
    ├── main/java/com/systemdesign/lld/filesystem/
    │   ├── command/
    │   │   ├── CatCommand.java               # Command · execute()
    │   │   ├── CdCommand.java                # Command · execute()
    │   │   ├── EchoCommand.java              # Command · execute()
    │   │   ├── ICommand.java                 # execute()
    │   │   ├── LsCommand.java                # Command · execute()
    │   │   ├── MkdirCommand.java             # Command · execute()
    │   │   ├── PwdCommand.java               # Command · execute()
    │   │   └── TouchCommand.java             # Command · execute()
    │   ├── composite/
    │   │   ├── Directory.java                # FileSystemNode · addChild()
    │   │   ├── File.java                     # content
    │   │   └── FileSystemNode.java           # name, parent, createdTime
    │   ├── strategy/
    │   │   ├── DetailedListingStrategy.java  # ListingStrategy · list()
    │   │   ├── IListingStrategy.java         # list()
    │   │   └── SimpleListingStrategy.java    # ListingStrategy · list()
    │   ├── FileSystem.java                   # createDirectory(), createFile()
    │   ├── FileSystemDemo.java               # Run the course scenarios
    │   └── Shell.java                        # executeCommand()
    └── test/java/com/systemdesign/lld/filesystem/
        └── FileSystemTest.java               # Directory lookup and file content
```

<details>
<summary>Browse source files</summary>

| Folder | Source files |
|---|---|
| `command` | [CatCommand.java](./src/main/java/com/systemdesign/lld/filesystem/command/CatCommand.java) · [CdCommand.java](./src/main/java/com/systemdesign/lld/filesystem/command/CdCommand.java) · [EchoCommand.java](./src/main/java/com/systemdesign/lld/filesystem/command/EchoCommand.java) · [ICommand.java](./src/main/java/com/systemdesign/lld/filesystem/command/ICommand.java) · [LsCommand.java](./src/main/java/com/systemdesign/lld/filesystem/command/LsCommand.java) · [MkdirCommand.java](./src/main/java/com/systemdesign/lld/filesystem/command/MkdirCommand.java) · [PwdCommand.java](./src/main/java/com/systemdesign/lld/filesystem/command/PwdCommand.java) · [TouchCommand.java](./src/main/java/com/systemdesign/lld/filesystem/command/TouchCommand.java) |
| `composite` | [Directory.java](./src/main/java/com/systemdesign/lld/filesystem/composite/Directory.java) · [File.java](./src/main/java/com/systemdesign/lld/filesystem/composite/File.java) · [FileSystemNode.java](./src/main/java/com/systemdesign/lld/filesystem/composite/FileSystemNode.java) |
| `strategy` | [DetailedListingStrategy.java](./src/main/java/com/systemdesign/lld/filesystem/strategy/DetailedListingStrategy.java) · [IListingStrategy.java](./src/main/java/com/systemdesign/lld/filesystem/strategy/IListingStrategy.java) · [SimpleListingStrategy.java](./src/main/java/com/systemdesign/lld/filesystem/strategy/SimpleListingStrategy.java) |
| Main | [FileSystem.java](./src/main/java/com/systemdesign/lld/filesystem/FileSystem.java) · [FileSystemDemo.java](./src/main/java/com/systemdesign/lld/filesystem/FileSystemDemo.java) · [Shell.java](./src/main/java/com/systemdesign/lld/filesystem/Shell.java) |
| Local test | [FileSystemTest.java](./src/test/java/com/systemdesign/lld/filesystem/FileSystemTest.java) |

</details>

---

## Quickstart

[Code Implementation](https://algomaster.io/learn/low-level-design/design-in-memory-file-system#4-code-implementation) · [Run and Test](https://algomaster.io/learn/low-level-design/design-in-memory-file-system#5-run-and-test)

The files `ICommand.java` and `IListingStrategy.java` declare `Command` and `ListingStrategy` respectively.

From this folder, run the local check for **directory lookup and file content** and then the course demo with JDK 25.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.lld.filesystem.FileSystemTest
java -cp "$classes" com.systemdesign.lld.filesystem.FileSystemDemo
```

<details>
<summary>Sample output from one run</summary>

```text
Passed — Directory lookup and file content

$ pwd
/

$ mkdir /home

$ mkdir /home/user

$ touch /home/user/file1.txt

$ ls -l /home
d	user	2026-12-28T07:34:46.114566Z

$ cd /home/user

$ pwd
/home/user

$ ls
file1.txt  

$ echo 'Hello World!' > file1.txt

$ cat file1.txt
Hello World!

$ echo 'Overwriting content' > file1.txt

$ cat file1.txt
Overwriting content

$ mkdir documents

$ cd documents

$ pwd
/home/user/documents

$ touch report.docx

$ ls
report.docx  

$ cd ..

$ pwd
/home/user

$ ls -l
f	file1.txt	2026-12-28T07:34:46.114915Z
d	documents	2026-12-28T07:34:46.125548Z

$ cd /

$ pwd
/

$ ls -l
d	home	2026-12-28T07:34:46.114469Z

$ cd /nonexistent/path
Error: '/nonexistent/path' is not a directory.
```

</details>

---

## Concurrency and Thread Safety

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-in-memory-file-system#6-concurrency-and-thread-safety)

The directory map supports concurrent entry operations. Resolving a path and modifying its target spans several lookups. A removal can invalidate an earlier lookup.

<details>
<summary>Concurrency snippets · read in context</summary>

```java
public FileSystemNode addChildIfAbsent(FileSystemNode node) {

    FileSystemNode existing = children.putIfAbsent(node.getName(), node);
    return existing == null ? node : existing;
}

FileSystemNode newNode = isDirectory ? new Directory(name, parent) : new File(name, parent);
if (parent.addChildIfAbsent(newNode) != newNode) {
    System.out.println("Error: Node '" + name + "' already exists in '" + parent.getPath() + "'.");
}
```

```java
private final Object structureLock = new Object();

public void move(String sourcePath, String destDirPath) {
    synchronized (structureLock) {
        FileSystemNode node = getNode(sourcePath);
        FileSystemNode destNode = getNode(destDirPath);
        if (node == null || !(destNode instanceof Directory)) {
            System.out.println("Error: invalid move.");
            return;
        }
        Directory dest = (Directory) destNode;
        node.getParent().removeChild(node.getName());
        node.setParent(dest);
        dest.addChild(node);
    }
}

public void delete(String path) {
    synchronized (structureLock) {
        FileSystemNode node = getNode(path);
        if (node == null || node.getParent() == null) {
            System.out.println("Error: cannot delete '" + path + "'.");
            return;
        }
        node.getParent().removeChild(node.getName());
    }
}
```

```java
public Map<String, FileSystemNode> getChildren() {

    return Collections.unmodifiableMap(new HashMap<>(children));
}

public void list(Directory dir) {
    for (FileSystemNode node : dir.getChildren().values()) {
        System.out.println(node.getName());
    }
}
```

</details>

---

## Extensions

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-in-memory-file-system#7-extensions)

These are follow-up snippets from the lesson. They assume the surrounding classes and stay separate from the runnable demo.

<details>
<summary>File Permissions and Ownership</summary>

```java
protected String owner;
protected boolean readable = true;
protected boolean writable = true;

public boolean canRead(String user)  { return readable  && user.equals(owner); }
public boolean canWrite(String user) { return writable && user.equals(owner); }

public String readFile(String path, String user) {
    FileSystemNode node = getNode(path);
    if (node instanceof File && node.canRead(user)) {
        return ((File) node).getContent();
    }
    System.out.println("Error: permission denied for '" + path + "'.");
    return "";
}
```

</details>

<details>
<summary>Symbolic Links</summary>

```java
class SymbolicLink extends FileSystemNode {
    private final String targetPath;
    public SymbolicLink(String name, Directory parent, String targetPath) {
        super(name, parent);
        this.targetPath = targetPath;
    }
    public String getTargetPath() { return targetPath; }
}

if (current instanceof SymbolicLink) {
    current = getNode(((SymbolicLink) current).getTargetPath());
}
```

</details>

<details>
<summary>Recursive Search by Name or Pattern</summary>

```java
private void search(Directory dir, String pattern, List<String> results) {
    for (FileSystemNode node : dir.getChildren().values()) {
        if (node.getName().matches(pattern)) {
            results.add(node.getPath());
        }
        if (node instanceof Directory) {
            search((Directory) node, pattern, results);
        }
    }
}
```

</details>
