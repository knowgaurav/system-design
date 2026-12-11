# Design Task Management System

> **Track** Low-Level Design · **Stack** Java 25 · **Key Concepts** `State`, `Subtasks`, `Sorting Strategy`, `Activity history`

`Task` owns its `TaskState`, assignee, priority and subtasks. `TaskList` orders a view using `TaskSortStrategy`. `TaskManagementSystem` coordinates changes across tasks.

← [Back to Low-Level Design](../../README.md) · [AlgoMaster · 3.3 Full Class Diagram](https://algomaster.io/learn/low-level-design/design-task-management-system#3-3-full-class-diagram)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

---

## Interview Revision

**Walkthrough**  A parent has two subtasks. Finishing only the first leaves the parent incomplete. Once the second finishes, recheck the parent’s own state before allowing completion.

**Trace the demo** · [TaskManagementSystemDemo](./src/main/java/com/systemdesign/lld/taskmanagement/TaskManagementSystemDemo.java)

The enhancement subtask has its own activity log. Trace its status and assignment there, then compare those events with its position in the task list.

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Why keep completion rules on Task?** | The task knows its state and its children. A list or UI could otherwise mark a blocked task done without checking dependencies. |
| **How would you change ordering?** | Pass `SortByPriority` or `SortByDueDate` to the list. The underlying tasks and their workflow stay unchanged. |
| **What must an activity log capture under contention?** | Read the old state, validate the transition, apply it and record the change together. Otherwise two edits can both report the same starting state. |
| **Why save a filter rather than its results?** | A saved label query can include newly tagged tasks and exclude completed tasks on the next read. A copied list would go stale unless maintained on every update. |

---

## Design Overview

The diagram follows the course model. The [project layout](#project-layout) maps it to Java files.

```mermaid
classDiagram
    direction TB
    class TaskStatus {
        <<enumeration>>
        TODO
        IN_PROGRESS
        DONE
        BLOCKED
    }

    class TaskPriority {
        <<enumeration>>
        LOW
        MEDIUM
        HIGH
        CRITICAL
    }

    class User {
        -String id
        -String name
        -String email
    }

    class Tag {
        -String name
    }

    class Comment {
        -String id
        -String content
        -User author
        -Date timestamp
    }

    class ActivityLog {
        -String description
        -LocalDateTime timestamp
    }

    class TaskState {
        <<interface>>
        +startProgress(Task)
        +completeTask(Task)
        +blockTask(Task)
        +reopenTask(Task)
        +getStatus() TaskStatus
    }

    class TodoState {
        +startProgress(Task)
        +blockTask(Task)
        +getStatus() TaskStatus
    }

    class InProgressState {
        +completeTask(Task)
        +blockTask(Task)
        +reopenTask(Task)
        +getStatus() TaskStatus
    }

    class DoneState {
        +reopenTask(Task)
        +getStatus() TaskStatus
    }

    class BlockedState {
        +startProgress(Task)
        +reopenTask(Task)
        +getStatus() TaskStatus
    }

    class TaskSortStrategy {
        <<interface>>
        +sort(List~Task~)
    }

    class SortByPriority {
        +sort(List~Task~)
    }

    class SortByDueDate {
        +sort(List~Task~)
    }

    class Task {
        -String id
        -String title
        -TaskState currentState
        -TaskPriority priority
        -User assignee
        -List~Task~ subtasks
        +startProgress()
        +completeTask()
        +blockTask()
        +reopenTask()
        +canComplete() boolean
        +setAssignee(User)
        +addSubtask(Task)
        +addTag(Tag)
    }

    class TaskList {
        -String id
        -String name
        -List~Task~ tasks
        +addTask(Task)
        +getTasks() List~Task~
        +display()
    }

    class TaskManagementSystem {
        -Map users
        -Map tasks
        -Map taskLists
        +createTask(String, String, LocalDate, TaskPriority, String) Task
        +searchTasks(String, TaskSortStrategy) List~Task~
    }

    TaskState <|.. TodoState
    TaskState <|.. InProgressState
    TaskState <|.. DoneState
    TaskState <|.. BlockedState
    TaskSortStrategy <|.. SortByPriority
    TaskSortStrategy <|.. SortByDueDate
    Task --> TaskState
    Task --> TaskPriority
    Task --> User
    Task --> Tag
    Task *-- Comment
    Task *-- ActivityLog
    Task --> Task : subtasks
    TaskList *-- Task
    TaskManagementSystem --> TaskList
    TaskManagementSystem --> User
    TaskManagementSystem --> Task
```

## Complexity Analysis

| Operation | Time | Extra space | Assumptions |
|---|---|---|---|
| Check direct subtasks | $O(K)$ | $O(1)$ | Scan K children with a stored completion state. |
| Sort a list | $O(N \log N)$ | $O(N)$ | Sorted copy of N tasks. |

---

## Project Layout

```text
design-task-management-system/
├── README.md
└── src/
    ├── main/java/com/systemdesign/lld/taskmanagement/
    │   ├── entities/
    │   │   ├── ActivityLog.java           # description, timestamp
    │   │   ├── Comment.java               # id, content, author, timestamp
    │   │   ├── Tag.java                   # name
    │   │   ├── Task.java                  # updatePriority(), addComment()
    │   │   ├── TaskList.java              # addTask(), display()
    │   │   └── User.java                  # id, name, email
    │   ├── enums/
    │   │   ├── TaskPriority.java          # LOW, MEDIUM, HIGH, CRITICAL
    │   │   └── TaskStatus.java            # TODO, IN_PROGRESS, DONE, BLOCKED
    │   ├── states/
    │   │   ├── BlockedState.java          # startProgress(), completeTask()
    │   │   ├── DoneState.java             # startProgress(), completeTask()
    │   │   ├── InProgressState.java       # startProgress(), completeTask()
    │   │   ├── TaskState.java             # startProgress(), completeTask()
    │   │   └── TodoState.java             # startProgress(), completeTask()
    │   ├── strategy/
    │   │   ├── SortByDueDate.java         # TaskSortStrategy · sort()
    │   │   ├── SortByPriority.java        # TaskSortStrategy · sort()
    │   │   └── TaskSortStrategy.java      # sort()
    │   ├── TaskManagementSystem.java      # createUser(), createTaskList()
    │   └── TaskManagementSystemDemo.java  # Run the course scenarios
    └── test/java/com/systemdesign/lld/taskmanagement/
        └── TaskManagerTest.java           # Task lifecycle and status lookup
```

<details>
<summary>Browse source files</summary>

| Folder | Source files |
|---|---|
| `entities` | [ActivityLog.java](./src/main/java/com/systemdesign/lld/taskmanagement/entities/ActivityLog.java) · [Comment.java](./src/main/java/com/systemdesign/lld/taskmanagement/entities/Comment.java) · [Tag.java](./src/main/java/com/systemdesign/lld/taskmanagement/entities/Tag.java) · [Task.java](./src/main/java/com/systemdesign/lld/taskmanagement/entities/Task.java) · [TaskList.java](./src/main/java/com/systemdesign/lld/taskmanagement/entities/TaskList.java) · [User.java](./src/main/java/com/systemdesign/lld/taskmanagement/entities/User.java) |
| `enums` | [TaskPriority.java](./src/main/java/com/systemdesign/lld/taskmanagement/enums/TaskPriority.java) · [TaskStatus.java](./src/main/java/com/systemdesign/lld/taskmanagement/enums/TaskStatus.java) |
| `states` | [BlockedState.java](./src/main/java/com/systemdesign/lld/taskmanagement/states/BlockedState.java) · [DoneState.java](./src/main/java/com/systemdesign/lld/taskmanagement/states/DoneState.java) · [InProgressState.java](./src/main/java/com/systemdesign/lld/taskmanagement/states/InProgressState.java) · [TaskState.java](./src/main/java/com/systemdesign/lld/taskmanagement/states/TaskState.java) · [TodoState.java](./src/main/java/com/systemdesign/lld/taskmanagement/states/TodoState.java) |
| `strategy` | [SortByDueDate.java](./src/main/java/com/systemdesign/lld/taskmanagement/strategy/SortByDueDate.java) · [SortByPriority.java](./src/main/java/com/systemdesign/lld/taskmanagement/strategy/SortByPriority.java) · [TaskSortStrategy.java](./src/main/java/com/systemdesign/lld/taskmanagement/strategy/TaskSortStrategy.java) |
| Main | [TaskManagementSystem.java](./src/main/java/com/systemdesign/lld/taskmanagement/TaskManagementSystem.java) · [TaskManagementSystemDemo.java](./src/main/java/com/systemdesign/lld/taskmanagement/TaskManagementSystemDemo.java) |
| Local test | [TaskManagerTest.java](./src/test/java/com/systemdesign/lld/taskmanagement/TaskManagerTest.java) |

</details>

---

## Quickstart

[Code Implementation](https://algomaster.io/learn/low-level-design/design-task-management-system#4-code-implementation) · [Run and Test](https://algomaster.io/learn/low-level-design/design-task-management-system#5-run-and-test)

From this folder, run the local check for **task lifecycle and status lookup** and then the course demo with JDK 25.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.lld.taskmanagement.TaskManagerTest
java -cp "$classes" com.systemdesign.lld.taskmanagement.TaskManagementSystemDemo
```

<details>
<summary>Sample output from one run</summary>

```text
Passed — Task lifecycle and status lookup

--- Task List: Enhancements ---
- Enhancement Task [TODO, LOW, Due: 2026-12-30]
  - Enhancement sub task [TODO, MEDIUM, Due: 2026-12-29]
-----------------------------------
--- Task List: Enhancements ---
- Enhancement Task [TODO, LOW, Due: 2026-12-30]
  - Enhancement sub task [IN_PROGRESS, MEDIUM, Due: 2026-12-29]
-----------------------------------

Tasks with keyword Task:
Enhancement sub task
Enhancement Task
Bug Fix Task

TODO Tasks:
Bug Fix Task
Enhancement Task

Task for Jane Smith:
Enhancement sub task
--- Task List: Enhancements ---
- Enhancement Task [TODO, LOW, Due: 2026-12-30]
  - Enhancement sub task [DONE, MEDIUM, Due: 2026-12-29]
-----------------------------------

Tags on Enhancement Task:
  feature

Comments on Enhancement sub task:
  John Doe: Initial mockups ready

Activity log for Enhancement sub task:
  - Task created with title: Enhancement sub task
  - Status changed to: IN_PROGRESS
  - Assigned to Jane Smith
  - Status changed to: DONE
  - Comment added by John Doe
```

</details>

---

## Concurrency and Thread Safety

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-task-management-system#6-concurrency-and-thread-safety)

A task lock protects mutations on that task. Updating its status and finding it through the system’s indexes involve different objects. Review which state a concurrent search can observe.

<details>
<summary>Concurrency snippets · read in context</summary>

```java
public synchronized void startProgress() { currentState.startProgress(this); }
public synchronized void completeTask()  { currentState.completeTask(this); }
public synchronized void reopenTask()    { currentState.reopenTask(this); }

void setState(TaskState state) {
    this.currentState = state;
    addLog("Status changed to: " + state.getStatus());
}
```

```java
public synchronized void setAssignee(User user) {
    this.assignee = user;
    addLog("Assigned to " + user.getName());
}
```

```java
class TaskList {

    private final List<Task> tasks = new CopyOnWriteArrayList<>();

    public void addTask(Task task) { tasks.add(task); }

    public List<Task> getTasks() {
        return new ArrayList<>(tasks);
    }
}
```

</details>

---

## Extensions

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-task-management-system#7-extensions)

These are follow-up snippets from the lesson. They assume the surrounding classes and stay separate from the runnable demo.

<details>
<summary>Subtask Completion Rules and Dependencies</summary>

```java
class InProgressState implements TaskState {
    @Override
    public void completeTask(Task task) {
        if (task.hasOpenSubtasks()) {
            System.out.println("Cannot complete: open subtasks remain.");
            return;
        }
        task.setState(new DoneState());
    }

}

public boolean hasOpenSubtasks() {
    return subtasks.stream().anyMatch(t -> t.getStatus() != TaskStatus.DONE);
}
public boolean isBlocked() {
    return dependsOn.stream().anyMatch(t -> t.getStatus() != TaskStatus.DONE);
}
```

</details>

<details>
<summary>Labels and Saved Filters</summary>

```java
class SavedFilter {
    private final String name;
    private final Predicate<Task> predicate;

    public SavedFilter(String name, Predicate<Task> predicate) {
        this.name = name;
        this.predicate = predicate;
    }

    public List<Task> apply(Collection<Task> tasks) {
        return tasks.stream().filter(predicate).toList();
    }
}

Predicate<Task> highBugsForMe =
    t -> t.getPriority() == TaskPriority.HIGH
      && t.getTags().stream().anyMatch(tag -> tag.getName().equals("bug"))
      && me.equals(t.getAssignee());
```

</details>

<details>
<summary>Reacting to Changes with the Observer Pattern</summary>

```java
interface TaskObserver {
    void update(Task task, String changeType);
}

class ActivityLogger implements TaskObserver {
    @Override
    public void update(Task task, String changeType) {
        System.out.println("LOG: '" + task.getTitle() + "' changed (" + changeType + ")");
    }
}

private final List<TaskObserver> observers = new ArrayList<>();
public void addObserver(TaskObserver o) { observers.add(o); }
private void notifyObservers(String changeType) {
    for (TaskObserver o : observers) o.update(this, changeType);
}
```

</details>

<details>
<summary>Due-Date Reminders and Scheduling</summary>

```java
class ReminderObserver implements TaskObserver {
    @Override
    public void update(Task task, String changeType) {
        if ("due_soon".equals(changeType)) {
            System.out.println("Reminder: '" + task.getTitle()
                + "' is due on " + task.getDueDate());
        }
    }
}

class ReminderScheduler {
    public void scan(Collection<Task> tasks) {
        LocalDate soon = LocalDate.now().plusDays(1);
        for (Task task : tasks) {
            if (task.getDueDate() != null && !task.getDueDate().isAfter(soon)) {
                task.notifyObservers("due_soon");
            }
        }
    }
}
```

</details>
