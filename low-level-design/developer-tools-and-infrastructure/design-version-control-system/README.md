# Design Version Control System

> **Track** Low-Level Design · **Stack** Java 25 · **Key Concepts** `Composite snapshot`, `Commit history`, `Branch pointers`, `Merge`

`CommitManager` stores immutable revisions. Each `Commit` points to its parent and a `Directory` snapshot. `BranchManager` maintains branch heads while `VersionControlSystem` coordinates changes to the working tree.

← [Back to Low-Level Design](../../README.md) · [AlgoMaster · 3.3 Full Class Diagram](https://algomaster.io/learn/low-level-design/design-version-control-system#3-3-full-class-diagram)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

---

## Interview Revision

**Walkthrough**  Two branches begin at the same commit. A change on one branch advances only that branch’s head. Checking out the other branch should still show the old file contents.

**Trace the demo** · [VersionControlSystemDemo](./src/main/java/com/systemdesign/lld/versioncontrol/VersionControlSystemDemo.java)

Create a feature branch, add tests there, then switch back to main. Compare the two working trees to see how the branch pointer selects the stored snapshot.

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Why clone the working directory at commit time?** | A shared mutable file would let future edits rewrite the past. The snapshot must isolate the directory tree and each file’s contents. |
| **How can two writers lose a commit?** | Both can read the same head and then overwrite it. Serialize creation and head advancement or reject an update whose expected parent is stale. |
| **How does a three-way merge expose a conflict?** | Compare each branch with their common ancestor. Accept a one-sided change. If both sides changed the same file differently, request a resolution before advancing the target. |
| **How does a release tag differ from a branch?** | A branch head advances when new commits arrive. A release tag identifies one revision so its snapshot can be found again after the branch moves. |

---

## Design Overview

The diagram follows the course model. The [project layout](#project-layout) maps it to Java files.

```mermaid
classDiagram
    direction TB
    class FileSystemNode {
        <<abstract>>
        #String name
        +clone() FileSystemNode
        +print(String indent) void
    }

    class File {
        -String content
        +clone() FileSystemNode
        +print(String indent) void
    }

    class Directory {
        -Map~String, FileSystemNode~ children
        +addChild(FileSystemNode node) void
        +getChild(String name) FileSystemNode
        +clone() FileSystemNode
        +print(String indent) void
    }

    class Commit {
        -String id
        -String message
        -String author
        -LocalDateTime timestamp
        -Commit parent
        -Directory rootSnapshot
    }

    class CommitManager {
        -Map~String, Commit~ commits
        +createCommit(String author, String message, Commit parent, Directory rootSnapshot) Commit
        +getCommit(String commitId) Commit
        +printHistory(Commit headCommit) void
    }

    class Branch {
        -String name
        -Commit head
    }

    class BranchManager {
        -Map~String, Branch~ branches
        -Branch currentBranch
        +createBranch(String name, Commit head) void
        +switchBranch(String name) boolean
        +updateHead(Commit newHead) void
    }

    class VersionControlSystem {
        -VersionControlSystem instance
        -CommitManager commitManager
        -BranchManager branchManager
        -Directory workingDirectory
        +getInstance() VersionControlSystem
        +commit(String author, String message) String
        +createBranch(String name) void
        +checkoutBranch(String name) void
        +revert(String commitId) void
        +log() void
        +printCurrentState() void
    }

    FileSystemNode <|-- File
    FileSystemNode <|-- Directory
    Directory o--> FileSystemNode : children
    Commit o--> Directory : rootSnapshot
    Commit --> Commit : parent
    CommitManager o--> Commit : commits
    Branch --> Commit : head
    BranchManager o--> Branch : branches
    VersionControlSystem *-- CommitManager
    VersionControlSystem *-- BranchManager
    VersionControlSystem o--> Directory : workingDirectory
```

## Complexity Analysis

| Operation | Time | Extra space | Assumptions |
|---|---|---|---|
| Create a branch | $O(1)$ | $O(1)$ | A name and a reference to the current head. |
| Clone a snapshot | $O(N)$ | $O(N)$ | Visit N files and directories, sharing immutable text where possible. |
| Follow parent links | $O(H)$ | $O(1)$ | Stream H commits without collecting a separate history list. |

---

## Project Layout

```text
design-version-control-system/
├── README.md
└── src/
    ├── main/java/com/systemdesign/lld/versioncontrol/
    │   ├── entities/
    │   │   ├── Branch.java                # name, head
    │   │   └── Commit.java                # id, message, author, timestamp
    │   ├── filesystem/
    │   │   ├── Directory.java             # FileSystemNode · addChild(), clone()
    │   │   ├── File.java                  # FileSystemNode · clone(), print()
    │   │   └── FileSystemNode.java        # clone(), print()
    │   ├── managers/
    │   │   ├── BranchManager.java         # createBranch(), switchBranch()
    │   │   └── CommitManager.java         # createCommit(), printHistory()
    │   ├── VersionControlSystem.java      # commit(), createBranch()
    │   └── VersionControlSystemDemo.java  # Run the course scenarios
    └── test/java/com/systemdesign/lld/versioncontrol/
        └── VersionControlTest.java        # Independent file snapshots
```

<details>
<summary>Browse source files</summary>

| Folder | Source files |
|---|---|
| `entities` | [Branch.java](./src/main/java/com/systemdesign/lld/versioncontrol/entities/Branch.java) · [Commit.java](./src/main/java/com/systemdesign/lld/versioncontrol/entities/Commit.java) |
| `filesystem` | [Directory.java](./src/main/java/com/systemdesign/lld/versioncontrol/filesystem/Directory.java) · [File.java](./src/main/java/com/systemdesign/lld/versioncontrol/filesystem/File.java) · [FileSystemNode.java](./src/main/java/com/systemdesign/lld/versioncontrol/filesystem/FileSystemNode.java) |
| `managers` | [BranchManager.java](./src/main/java/com/systemdesign/lld/versioncontrol/managers/BranchManager.java) · [CommitManager.java](./src/main/java/com/systemdesign/lld/versioncontrol/managers/CommitManager.java) |
| Main | [VersionControlSystem.java](./src/main/java/com/systemdesign/lld/versioncontrol/VersionControlSystem.java) · [VersionControlSystemDemo.java](./src/main/java/com/systemdesign/lld/versioncontrol/VersionControlSystemDemo.java) |
| Local test | [VersionControlTest.java](./src/test/java/com/systemdesign/lld/versioncontrol/VersionControlTest.java) |

</details>

---

## Quickstart

[Code Implementation](https://algomaster.io/learn/low-level-design/design-version-control-system#4-code-implementation) · [Run and Test](https://algomaster.io/learn/low-level-design/design-version-control-system#5-run-and-test)

From this folder, run the local check for **independent file snapshots** and then the course demo with JDK 25.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.lld.versioncontrol.VersionControlTest
java -cp "$classes" com.systemdesign.lld.versioncontrol.VersionControlSystemDemo
```

<details>
<summary>Sample output from one run</summary>

```text
Passed — Independent file snapshots

Initializing Version Control System...

--- Current Working Directory State ---
+ root (Directory)

1. Making initial changes and committing...
Committed cdcef7d3 to branch main

--- Current Working Directory State ---
+ root (Directory)
  - README.md (File)
  + src (Directory)
    - Main.java (File)

2. Modifying a file and committing again...
Committed 11d1b6fd to branch main

--- Current Working Directory State ---
+ root (Directory)
  - README.md (File)
  + src (Directory)
    - Main.java (File)

--- Commit History for branch 'main' ---
Commit: 11d1b6fd
Author: Alice
Date: 2026-12-28T13:04:46.353512
Message: Update README documentation
--------------------
Commit: cdcef7d3
Author: Alice
Date: 2026-12-28T13:04:46.352858
Message: Add README and initial source structure
--------------------
Commit: 29ab362c
Author: system
Date: 2026-12-28T13:04:46.350644
Message: Initial commit
--------------------

3. Creating a new branch 'feature/add-tests'...
Created branch 'feature/add-tests'.
Switched to branch 'feature/add-tests'.

4. Working on the new branch...
Committed ac809edb to branch feature/add-tests

--- Current Working Directory State ---
+ root (Directory)
  - README.md (File)
  + src (Directory)
    - Main.java (File)
  + tests (Directory)
    - VCS_Test.java (File)

--- Commit History for branch 'feature/add-tests' ---
Commit: ac809edb
Author: Bob
Date: 2026-12-28T13:04:46.354312
Message: Add test directory and initial test file
--------------------
Commit: 11d1b6fd
Author: Alice
Date: 2026-12-28T13:04:46.353512
Message: Update README documentation
--------------------
Commit: cdcef7d3
Author: Alice
Date: 2026-12-28T13:04:46.352858
Message: Add README and initial source structure
--------------------
Commit: 29ab362c
Author: system
Date: 2026-12-28T13:04:46.350644
Message: Initial commit
--------------------

5. Switching back to 'main' branch...
Switched to branch 'main'.

--- Current Working Directory State ---
+ root (Directory)
  - README.md (File)
  + src (Directory)
    - Main.java (File)

--- Commit History for branch 'main' ---
Commit: 11d1b6fd
Author: Alice
Date: 2026-12-28T13:04:46.353512
Message: Update README documentation
--------------------
Commit: cdcef7d3
Author: Alice
Date: 2026-12-28T13:04:46.352858
Message: Add README and initial source structure
--------------------
Commit: 29ab362c
Author: system
Date: 2026-12-28T13:04:46.350644
Message: Initial commit
--------------------

6. Reverting 'main' branch to the first commit...
Repository state reverted to commit cdcef7d3

--- Current Working Directory State ---
+ root (Directory)
  - README.md (File)
  + src (Directory)
    - Main.java (File)

History of 'main' after reverting:

--- Commit History for branch 'main' ---
Commit: cdcef7d3
Author: Alice
Date: 2026-12-28T13:04:46.352858
Message: Add README and initial source structure
--------------------
Commit: 29ab362c
Author: system
Date: 2026-12-28T13:04:46.350644
Message: Initial commit
--------------------
```

</details>

---

## Concurrency and Thread Safety

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-version-control-system#6-concurrency-and-thread-safety)

Synchronized singleton creation leaves repository operations independent. A commit must snapshot one working tree and advance the intended branch without racing a checkout.

<details>
<summary>Concurrency snippets · read in context</summary>

```java
private final Object commitLock = new Object();

public String commit(String author, String message) {
    synchronized (commitLock) {
        Commit parentCommit = branchManager.getCurrentBranch().getHead();
        Directory snapshot = (Directory) workingDirectory.clone();
        Commit newCommit = commitManager.createCommit(author, message, parentCommit, snapshot);
        branchManager.updateHead(newCommit);
        return newCommit.getId();
    }
}
```

</details>

---

## Extensions

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-version-control-system#7-extensions)

These are follow-up snippets from the lesson. They assume the surrounding classes and stay separate from the runnable demo.

<details>
<summary>Merge and Conflict Resolution</summary>

```java
class MergeStrategy {
    public MergeResult merge(Commit base, Commit source, Commit target) {
        Map<String, String> merged = new HashMap<>();
        List<String> conflicts = new ArrayList<>();

        for (String path : allPaths(base, source, target)) {
            String inSource = contentAt(source, path);
            String inTarget = contentAt(target, path);
            String inBase = contentAt(base, path);
            if (changedInBoth(inBase, inSource, inTarget)) {
                conflicts.add(path);
            } else {
                merged.put(path, inSource.equals(inBase) ? inTarget : inSource);
            }
        }
        return new MergeResult(merged, conflicts);
    }
}
```

</details>

<details>
<summary>Tags and Releases</summary>

```java
class TagManager {
    private final Map<String, Tag> tags = new HashMap<>();

    public void createTag(String name, Commit commit, String tagger, String message) {
        if (tags.containsKey(name)) {
            System.out.println("Error: Tag '" + name + "' already exists.");
            return;
        }
        tags.put(name, new Tag(name, commit.getId(), tagger, message));
    }

    public Tag getTag(String name) {
        return tags.get(name);
    }
}
```

</details>

<details>
<summary>Diff Between Commits</summary>

```java
class DiffService {
    public DiffResult diff(Commit from, Commit to) {
        Map<String, String> oldFiles = flatten(from.getRootSnapshot());
        Map<String, String> newFiles = flatten(to.getRootSnapshot());
        DiffResult result = new DiffResult();
        for (String path : union(oldFiles.keySet(), newFiles.keySet())) {
            if (!oldFiles.containsKey(path)) result.added.add(path);
            else if (!newFiles.containsKey(path)) result.removed.add(path);
            else if (!oldFiles.get(path).equals(newFiles.get(path))) result.modified.add(path);
        }
        return result;
    }
}
```

</details>
