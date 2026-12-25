# Design Version Control System

> **Track** Low-Level Design · **Stack** Java 25 · **Key concepts** Immutable snapshots, branch pointers

Model revisions, branching, checkout, history and file-level differences entirely in memory.

← [Back to Low-Level Design](../../README.md)

## Design Overview

```mermaid
classDiagram
    direction TB
    class VersionControlSystemDemo {
        +main()
    }
    class VersionControlSystem {
        +head()
        +write()
        +remove()
        +dirty()
    }
    class CommitManager {
        +save()
        +diff()
    }
    class BranchManager {
        +create()
        +merge()
    }
    class FileSystemNode
    class File {
        +snapshot()
    }
    class Directory {
        +snapshot()
    }
    class Commit
    VersionControlSystemDemo ..> VersionControlSystem
    VersionControlSystem ..> Commit
    CommitManager ..> VersionControlSystem
    CommitManager ..> FileSystemNode
    CommitManager ..> Commit
    BranchManager ..> VersionControlSystem
    File ..|> FileSystemNode
    Directory ..|> FileSystemNode
```

### Rules and scope

A normal commit has one parent. A merge also records its second parent. A branch starts at the current snapshot. Checkout rejects unsaved edits. Nothing touches a filesystem or a real repository.

## Complexity and Trade-offs

Creating a revision copies F file mappings in O(F) time. Full snapshots keep history easy to inspect but use more memory than storing deltas. Three-way merging compares paths in both branches against their common ancestor.

## Extensions

Three-way merge with manual conflict resolution, release tags, revision differences and compare-and-commit.

Merge searches both parent chains for a common base. Conflicts leave the working tree unchanged until callers supply resolutions. History follows first parents while ancestry checks follow both.

## Concurrency and Thread Safety

All branch operations share the repository monitor. A caller can supply the expected head so two writers cannot both commit against the same revision. Snapshots and tags remain immutable.

## Test Coverage

- **Behavior**  [`branchIsolation`](./src/test/java/com/systemdesign/lld/versioncontrol/VersionControlTest.java), [`protectLocalEdits`](./src/test/java/com/systemdesign/lld/versioncontrol/VersionControlTest.java), [`addedAndRemovedFiles`](./src/test/java/com/systemdesign/lld/versioncontrol/VersionControlTest.java), [`threeWay`](./src/test/java/com/systemdesign/lld/versioncontrol/VersionControlTest.java), [`deletionMerge`](./src/test/java/com/systemdesign/lld/versioncontrol/VersionControlTest.java), [`commitDirectory`](./src/test/java/com/systemdesign/lld/versioncontrol/VersionControlTest.java)
- **Concurrency**  [`commitRace`](./src/main/java/com/systemdesign/lld/versioncontrol/concurrency/ConcurrencyDemo.java)

## Project Layout

**Entry points**

- [`VersionControlSystem.java`](./src/main/java/com/systemdesign/lld/versioncontrol/VersionControlSystem.java)
- [`VersionControlSystemDemo.java`](./src/main/java/com/systemdesign/lld/versioncontrol/VersionControlSystemDemo.java)

**concurrency**

- [`ConcurrencyDemo.java`](./src/main/java/com/systemdesign/lld/versioncontrol/concurrency/ConcurrencyDemo.java)

**entities**

- [`Branch.java`](./src/main/java/com/systemdesign/lld/versioncontrol/entities/Branch.java)
- [`Commit.java`](./src/main/java/com/systemdesign/lld/versioncontrol/entities/Commit.java)

**extensions**

- [`Change.java`](./src/main/java/com/systemdesign/lld/versioncontrol/extensions/Change.java)

**filesystem**

- [`Directory.java`](./src/main/java/com/systemdesign/lld/versioncontrol/filesystem/Directory.java)
- [`File.java`](./src/main/java/com/systemdesign/lld/versioncontrol/filesystem/File.java)
- [`FileSystemNode.java`](./src/main/java/com/systemdesign/lld/versioncontrol/filesystem/FileSystemNode.java)

**managers**

- [`BranchManager.java`](./src/main/java/com/systemdesign/lld/versioncontrol/managers/BranchManager.java)
- [`CommitManager.java`](./src/main/java/com/systemdesign/lld/versioncontrol/managers/CommitManager.java)

**tests**

- [`VersionControlTest.java`](./src/test/java/com/systemdesign/lld/versioncontrol/VersionControlTest.java)

## Quickstart

From the project directory, run these commands with JDK 25.

```bash
javac -Xlint:all -Werror -d out $(find src -name '*.java')
java -cp out com.systemdesign.lld.versioncontrol.VersionControlTest
java -cp out com.systemdesign.lld.versioncontrol.VersionControlSystemDemo
java -cp out com.systemdesign.lld.versioncontrol.concurrency.ConcurrencyDemo
```

### Verified Output

```text
  [PASS] branchIsolation
  [PASS] protectLocalEdits
  [PASS] addedAndRemovedFiles
  [PASS] threeWay
  [PASS] deletionMerge
  [PASS] commitRace
  [PASS] commitDirectory
Results: 7 passed, 0 failed
[Change[path=main.txt, before=null, after=release]]
Verified commitRace
```
