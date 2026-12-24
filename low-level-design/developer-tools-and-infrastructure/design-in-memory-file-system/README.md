# Design In Memory File System

> **Track** Low-Level Design · **Stack** Java 25 · **Key concepts** Directory tree, ordered children

Create directories recursively, append text, read files, list sorted children and remove empty directories or files.

← [Back to Low-Level Design](../../README.md)

## Design Overview

```mermaid
classDiagram
    direction TB
    class FileSystemDemo {
        +main()
    }
    class FileSystem {
        +mkdirs()
        +permissions()
        +append()
        +read()
    }
    class Shell {
        +fs()
        +cwd()
        +cd()
        +path()
    }
    class File {
        +text()
        +append()
    }
    class Directory {
        +get()
        +names()
        +put()
        +remove()
    }
    class FileSystemNode {
        +owner()
        +permissions()
        +allowed()
        +require()
    }
    class DetailedListingStrategy {
        +describe()
    }
    class ICommand
    FileSystemDemo ..> FileSystem
    FileSystemDemo ..> Shell
    FileSystem ..> File
    FileSystem ..> Directory
    FileSystem ..> FileSystemNode
    Shell ..> FileSystem
    Shell ..> ICommand
    File --|> FileSystemNode
    Directory --|> FileSystemNode
    DetailedListingStrategy ..> FileSystemNode
    ICommand ..> Shell
```

### Rules and scope

Paths are absolute. Empty components and dot segments are invalid. Appending creates a file only when its parent already exists. Files and directories share names in the same directory.

## Complexity and Trade-offs

At depth D with at most B children per directory, lookup takes O(D log(B + 1)) plus path parsing. Sorted maps avoid sorting during listing.

## Extensions

Shell commands, ownership, permissions, symbolic links, atomic moves and recursive pattern search.

Links have absolute targets and are resolved for reading. Recursive search skips links to avoid cycles. Only an owner or root can change permissions. Paths reject parent traversal.

## Concurrency and Thread Safety

Tree traversal and each mutation use one filesystem monitor. A move validates both parents and ancestry before removing the source. Directory listings return snapshots.

## Test Coverage

- **Behavior**  [`nestedFiles`](./src/test/java/com/systemdesign/lld/filesystem/FileSystemTest.java), [`pathValidation`](./src/test/java/com/systemdesign/lld/filesystem/FileSystemTest.java), [`directoryRemoval`](./src/test/java/com/systemdesign/lld/filesystem/FileSystemTest.java), [`permissionThroughLink`](./src/test/java/com/systemdesign/lld/filesystem/FileSystemTest.java), [`moveAndSearch`](./src/test/java/com/systemdesign/lld/filesystem/FileSystemTest.java), [`ownerListing`](./src/test/java/com/systemdesign/lld/filesystem/FileSystemTest.java)
- **Concurrency**  [`parallelAppend`](./src/main/java/com/systemdesign/lld/filesystem/concurrency/ConcurrencyDemo.java)

## Project Layout

**Entry points**

- [`FileSystem.java`](./src/main/java/com/systemdesign/lld/filesystem/FileSystem.java)
- [`FileSystemDemo.java`](./src/main/java/com/systemdesign/lld/filesystem/FileSystemDemo.java)
- [`Shell.java`](./src/main/java/com/systemdesign/lld/filesystem/Shell.java)

**command**

- [`CatCommand.java`](./src/main/java/com/systemdesign/lld/filesystem/command/CatCommand.java)
- [`CdCommand.java`](./src/main/java/com/systemdesign/lld/filesystem/command/CdCommand.java)
- [`EchoCommand.java`](./src/main/java/com/systemdesign/lld/filesystem/command/EchoCommand.java)
- [`ICommand.java`](./src/main/java/com/systemdesign/lld/filesystem/command/ICommand.java)
- [`LsCommand.java`](./src/main/java/com/systemdesign/lld/filesystem/command/LsCommand.java)
- [`MkdirCommand.java`](./src/main/java/com/systemdesign/lld/filesystem/command/MkdirCommand.java)
- [`PwdCommand.java`](./src/main/java/com/systemdesign/lld/filesystem/command/PwdCommand.java)
- [`TouchCommand.java`](./src/main/java/com/systemdesign/lld/filesystem/command/TouchCommand.java)

**composite**

- [`Directory.java`](./src/main/java/com/systemdesign/lld/filesystem/composite/Directory.java)
- [`File.java`](./src/main/java/com/systemdesign/lld/filesystem/composite/File.java)
- [`FileSystemNode.java`](./src/main/java/com/systemdesign/lld/filesystem/composite/FileSystemNode.java)

**concurrency**

- [`ConcurrencyDemo.java`](./src/main/java/com/systemdesign/lld/filesystem/concurrency/ConcurrencyDemo.java)

**extensions**

- [`Link.java`](./src/main/java/com/systemdesign/lld/filesystem/extensions/Link.java)

**strategy**

- [`DetailedListingStrategy.java`](./src/main/java/com/systemdesign/lld/filesystem/strategy/DetailedListingStrategy.java)
- [`IListingStrategy.java`](./src/main/java/com/systemdesign/lld/filesystem/strategy/IListingStrategy.java)
- [`SimpleListingStrategy.java`](./src/main/java/com/systemdesign/lld/filesystem/strategy/SimpleListingStrategy.java)

**tests**

- [`FileSystemTest.java`](./src/test/java/com/systemdesign/lld/filesystem/FileSystemTest.java)

## Quickstart

From the project directory, run these commands with JDK 25.

```bash
javac -Xlint:all -Werror -d out $(find src -name '*.java')
java -cp out com.systemdesign.lld.filesystem.FileSystemTest
java -cp out com.systemdesign.lld.filesystem.FileSystemDemo
java -cp out com.systemdesign.lld.filesystem.concurrency.ConcurrencyDemo
```

### Verified Output

```text
  [PASS] nestedFiles
  [PASS] pathValidation
  [PASS] directoryRemoval
  [PASS] permissionThroughLink
  [PASS] moveAndSearch
  [PASS] parallelAppend
  [PASS] ownerListing
Results: 7 passed, 0 failed
hello world
[/docs/notes]
Verified parallelAppend
```
