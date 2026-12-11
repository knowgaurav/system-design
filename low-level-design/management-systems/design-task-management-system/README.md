# Design Task Management System

> **Track** Low-Level Design · **Stack** Java 25 · **Key concepts** Immutable tasks, workflow

Create and reassign tasks, advance them through the workflow and list pending work by owner.

← [Back to Low-Level Design](../../README.md)

## Design Overview

```mermaid
classDiagram
    direction TB
    class TaskManagementSystemDemo {
        +main()
    }
    class Project {
        +observe()
        +add()
        +requires()
        +advance()
    }
    class TaskManagementSystem {
        +create()
        +assign()
        +advance()
        +transition()
    }
    class TaskOrder {
        +sort()
    }
    class Workflow {
        +state()
        +next()
    }
    class InProgressState {
        +name()
        +allows()
    }
    class BlockedState {
        +name()
        +allows()
    }
    class TodoState {
        +name()
        +allows()
    }
    TaskManagementSystemDemo ..> Project
    TaskManagementSystemDemo ..> TaskOrder
    Project ..> TaskManagementSystem
    Project ..> TaskOrder
    TaskManagementSystem ..> Workflow
    Workflow ..> InProgressState
    Workflow ..> BlockedState
    Workflow ..> TodoState
    InProgressState ..> BlockedState
    BlockedState ..> InProgressState
    BlockedState ..> TodoState
    TodoState ..> InProgressState
    TodoState ..> BlockedState
```

### Rules and scope

The usual path is TODO, IN_PROGRESS and DONE. A task can also enter BLOCKED and must resume before completion. Completion prevents further changes. Equal deadlines sort by task ID.

## Complexity and Trade-offs

Each edit replaces an immutable record in expected O(1) time. Listing K open tasks among N tasks takes O(N + K log K). An owner index would also need updating on reassignment.

## Extensions

Dependency graph and subtasks, saved label filters, event listeners and scheduled reminders.

Cycle detection walks reachable tasks. Saved filters run on current snapshots. Pulling due reminders uses a caller-supplied date and emits each task once.

## Concurrency and Thread Safety

The project locks dependency checks and status changes together. Immutable task events go to a copy-on-write listener list after the update.

## Test Coverage

- **Behavior**  [`handoffAndCompletion`](./src/test/java/com/systemdesign/lld/taskmanagement/TaskManagerTest.java), [`deadlines`](./src/test/java/com/systemdesign/lld/taskmanagement/TaskManagerTest.java), [`immutablePreviousState`](./src/test/java/com/systemdesign/lld/taskmanagement/TaskManagerTest.java), [`cycleAndCompletion`](./src/test/java/com/systemdesign/lld/taskmanagement/TaskManagerTest.java), [`savedView`](./src/test/java/com/systemdesign/lld/taskmanagement/TaskManagerTest.java), [`sortBacklog`](./src/test/java/com/systemdesign/lld/taskmanagement/TaskManagerTest.java), [`blockedWork`](./src/test/java/com/systemdesign/lld/taskmanagement/TaskManagerTest.java)
- **Concurrency**  [`remindOnce`](./src/main/java/com/systemdesign/lld/taskmanagement/concurrency/ConcurrencyDemo.java)

## Project Layout

**Entry points**

- [`TaskManagementSystem.java`](./src/main/java/com/systemdesign/lld/taskmanagement/TaskManagementSystem.java)
- [`TaskManagementSystemDemo.java`](./src/main/java/com/systemdesign/lld/taskmanagement/TaskManagementSystemDemo.java)

**concurrency**

- [`ConcurrencyDemo.java`](./src/main/java/com/systemdesign/lld/taskmanagement/concurrency/ConcurrencyDemo.java)

**entities**

- [`ActivityLog.java`](./src/main/java/com/systemdesign/lld/taskmanagement/entities/ActivityLog.java)
- [`Comment.java`](./src/main/java/com/systemdesign/lld/taskmanagement/entities/Comment.java)
- [`Tag.java`](./src/main/java/com/systemdesign/lld/taskmanagement/entities/Tag.java)
- [`Task.java`](./src/main/java/com/systemdesign/lld/taskmanagement/entities/Task.java)
- [`TaskList.java`](./src/main/java/com/systemdesign/lld/taskmanagement/entities/TaskList.java)
- [`User.java`](./src/main/java/com/systemdesign/lld/taskmanagement/entities/User.java)

**enums**

- [`TaskPriority.java`](./src/main/java/com/systemdesign/lld/taskmanagement/enums/TaskPriority.java)
- [`TaskStatus.java`](./src/main/java/com/systemdesign/lld/taskmanagement/enums/TaskStatus.java)

**extensions**

- [`Project.java`](./src/main/java/com/systemdesign/lld/taskmanagement/extensions/Project.java)
- [`TaskOrder.java`](./src/main/java/com/systemdesign/lld/taskmanagement/extensions/TaskOrder.java)
- [`Workflow.java`](./src/main/java/com/systemdesign/lld/taskmanagement/extensions/Workflow.java)

**states**

- [`BlockedState.java`](./src/main/java/com/systemdesign/lld/taskmanagement/states/BlockedState.java)
- [`DoneState.java`](./src/main/java/com/systemdesign/lld/taskmanagement/states/DoneState.java)
- [`InProgressState.java`](./src/main/java/com/systemdesign/lld/taskmanagement/states/InProgressState.java)
- [`TaskState.java`](./src/main/java/com/systemdesign/lld/taskmanagement/states/TaskState.java)
- [`TodoState.java`](./src/main/java/com/systemdesign/lld/taskmanagement/states/TodoState.java)

**strategy**

- [`SortByDueDate.java`](./src/main/java/com/systemdesign/lld/taskmanagement/strategy/SortByDueDate.java)
- [`SortByPriority.java`](./src/main/java/com/systemdesign/lld/taskmanagement/strategy/SortByPriority.java)
- [`TaskSortStrategy.java`](./src/main/java/com/systemdesign/lld/taskmanagement/strategy/TaskSortStrategy.java)

**tests**

- [`TaskManagerTest.java`](./src/test/java/com/systemdesign/lld/taskmanagement/TaskManagerTest.java)

## Quickstart

From the project directory, run these commands with JDK 25.

```bash
javac -Xlint:all -Werror -d out $(find src -name '*.java')
java -cp out com.systemdesign.lld.taskmanagement.TaskManagerTest
java -cp out com.systemdesign.lld.taskmanagement.TaskManagementSystemDemo
java -cp out com.systemdesign.lld.taskmanagement.concurrency.ConcurrencyDemo
```

### Verified Output

```text
  [PASS] handoffAndCompletion
  [PASS] deadlines
  [PASS] immutablePreviousState
  [PASS] cycleAndCompletion
  [PASS] savedView
  [PASS] remindOnce
  [PASS] sortBacklog
  [PASS] blockedWork
Results: 8 passed, 0 failed
Task[id=1, title=Deploy, owner=Sam, due=1970-01-01, status=IN_PROGRESS]
[Task[id=1, title=Deploy, owner=Sam, due=1970-01-01, status=IN_PROGRESS]]
Verified remindOnce
```
