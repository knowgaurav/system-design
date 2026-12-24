# Design Task Scheduler

> **Track** Low-Level Design · **Stack** Java 25 · **Key Concepts** `Priority queue`, `Scheduling Strategy`, `Worker coordination`, `Retry`

`Task` describes the work. `ScheduledTask` adds its next execution time, sequence and status. `TaskSchedulerService` coordinates workers. `SchedulingStrategy` decides whether another execution is due.

← [Back to Low-Level Design](../../README.md) · [AlgoMaster · 3.3 Full Class Diagram](https://algomaster.io/learn/low-level-design/design-task-scheduler#3-3-full-class-diagram)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

---

## Interview Revision

**Walkthrough**  Two tasks share the same deadline. Their sequence numbers resolve the tie. A worker must claim one task before another worker looks at the queue. Recurring work receives a new execution time.

**Trace the demo** · [TaskSchedulerDemo](./src/main/java/com/systemdesign/lld/taskscheduler/TaskSchedulerDemo.java)

The one-time message and backup each have one deadline. The recurring message gets another execution time after completion. The worker name can change between runs.

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Why separate the task from the schedule?** | `OneTimeSchedulingStrategy` stops after the first run. `RecurringSchedulingStrategy` calculates a later execution. The same backup task can use either policy. |
| **How do two workers avoid executing the same task?** | Check readiness and remove the selected entry under one queue lock. Run the action outside that lock so producers can submit more work. |
| **How does shutdown interact with retries?** | Coordinate shutdown with admission and rescheduling. A failed job should re-enter only while retry policy and scheduler state allow it. Persist pending work if it must survive a restart. |
| **How does priority change the cost?** | The earliest deadline is the heap head. Choosing the highest priority among all ready jobs can require scanning the ready candidates. Future work must remain ineligible. |
| **What must survive a restart?** | Retain the task identity, next due time, recurrence and retry state. Recover the action before processing the queue. An interrupted task may have performed its side effect already. |

---

## Design Overview

The diagram follows the course model. The [project layout](#project-layout) maps it to Java files.

```mermaid
classDiagram
    direction TB
    class TaskStatus {
        <<enumeration>>
        SCHEDULED
        RUNNING
        COMPLETED
        FAILED
        CANCELLED
    }

    class Task {
        <<interface>>
        +execute()
    }

    class SchedulingStrategy {
        <<interface>>
        +getNextExecutionTime(timestamp lastExecutionTime) timestamp?
    }

    class TaskExecutionObserver {
        <<interface>>
        +onTaskStarted(ScheduledTask task)
        +onTaskCompleted(ScheduledTask task)
        +onTaskFailed(ScheduledTask task, Exception exception)
    }

    class OneTimeSchedulingStrategy {
        -timestamp executionTime
        +getNextExecutionTime(timestamp lastExecutionTime) timestamp?
    }

    class RecurringSchedulingStrategy {
        -duration interval
        +getNextExecutionTime(timestamp lastExecutionTime) timestamp?
    }

    class PrintMessageTask {
        -String message
        +execute()
    }

    class DataBackupTask {
        -String source
        -String destination
        +execute()
    }

    class LoggingObserver {
        +onTaskStarted(ScheduledTask task)
        +onTaskCompleted(ScheduledTask task)
        +onTaskFailed(ScheduledTask task, Exception exception)
    }

    class ScheduledTask {
        -String id
        -Task task
        -SchedulingStrategy strategy
        -timestamp nextExecutionTime
        -TaskStatus status
        -long sequenceNumber
        +compareTo(ScheduledTask other) int
        +hasMoreExecutions() boolean
        +updateForNextExecution()
    }

    class TaskSchedulerService {
        -priority_queue~ScheduledTask~ taskQueue
        -List~Thread~ workers
        -List~TaskExecutionObserver~ observers
        +schedule(Task task, SchedulingStrategy strategy) String
        +cancel(String taskId) boolean
        +shutdown()
    }

    class TaskSchedulerException {
        +TaskSchedulerException(String message)
        +TaskSchedulerException(String message, Exception cause)
    }

    ScheduledTask --> Task : wraps
    ScheduledTask --> SchedulingStrategy : uses
    ScheduledTask --> TaskStatus : tracks
    SchedulingStrategy <|.. OneTimeSchedulingStrategy
    SchedulingStrategy <|.. RecurringSchedulingStrategy
    Task <|.. PrintMessageTask
    Task <|.. DataBackupTask
    TaskExecutionObserver <|.. LoggingObserver
    TaskSchedulerService *-- ScheduledTask : manages
    TaskSchedulerService --> TaskExecutionObserver : notifies
    TaskSchedulerService --> TaskSchedulerException : throws
```

## Complexity Analysis

| Operation | Time | Extra space | Assumptions |
|---|---|---|---|
| Enqueue or remove the heap head | $O(\log N)$ | $O(1)$ | Heap adjustment for N tasks, excluding backing-array growth. |
| Inspect the earliest deadline | $O(1)$ | $O(1)$ | Peek at the queue head. |
| Find a task by ID | $O(N)$ | $O(1)$ | Scan a heap with no ID index. |

---

## Project Layout

```text
design-task-scheduler/
├── README.md
└── src/
    ├── main/java/com/systemdesign/lld/taskscheduler/
    │   ├── enums/
    │   │   └── TaskStatus.java                   # SCHEDULED, RUNNING, COMPLETED, FAILED …
    │   ├── exceptions/
    │   │   └── TaskSchedulerException.java       # Scheduling or worker lifecycle error
    │   ├── observers/
    │   │   ├── LoggingObserver.java              # onTaskStarted(), onTaskCompleted()
    │   │   └── TaskExecutionObserver.java        # onTaskStarted(), onTaskCompleted()
    │   ├── strategies/
    │   │   ├── OneTimeSchedulingStrategy.java    # Supply a single execution time
    │   │   ├── RecurringSchedulingStrategy.java  # interval, baseTime
    │   │   └── SchedulingStrategy.java           # getNextExecutionTime()
    │   ├── tasks/
    │   │   ├── DataBackupTask.java               # Task · execute()
    │   │   ├── PrintMessageTask.java             # Task · execute()
    │   │   └── Task.java                         # execute()
    │   ├── ScheduledTask.java                    # Task, schedule and next execution
    │   ├── TaskSchedulerDemo.java                # Run the course scenarios
    │   └── TaskSchedulerService.java             # Queue and worker lifecycle
    └── test/java/com/systemdesign/lld/taskscheduler/
        └── TaskSchedulerTest.java                # One-time and recurring execution
```

<details>
<summary>Browse source files</summary>

| Folder | Source files |
|---|---|
| `enums` | [TaskStatus.java](./src/main/java/com/systemdesign/lld/taskscheduler/enums/TaskStatus.java) |
| `exceptions` | [TaskSchedulerException.java](./src/main/java/com/systemdesign/lld/taskscheduler/exceptions/TaskSchedulerException.java) |
| `observers` | [LoggingObserver.java](./src/main/java/com/systemdesign/lld/taskscheduler/observers/LoggingObserver.java) · [TaskExecutionObserver.java](./src/main/java/com/systemdesign/lld/taskscheduler/observers/TaskExecutionObserver.java) |
| `strategies` | [OneTimeSchedulingStrategy.java](./src/main/java/com/systemdesign/lld/taskscheduler/strategies/OneTimeSchedulingStrategy.java) · [RecurringSchedulingStrategy.java](./src/main/java/com/systemdesign/lld/taskscheduler/strategies/RecurringSchedulingStrategy.java) · [SchedulingStrategy.java](./src/main/java/com/systemdesign/lld/taskscheduler/strategies/SchedulingStrategy.java) |
| `tasks` | [DataBackupTask.java](./src/main/java/com/systemdesign/lld/taskscheduler/tasks/DataBackupTask.java) · [PrintMessageTask.java](./src/main/java/com/systemdesign/lld/taskscheduler/tasks/PrintMessageTask.java) · [Task.java](./src/main/java/com/systemdesign/lld/taskscheduler/tasks/Task.java) |
| Main | [ScheduledTask.java](./src/main/java/com/systemdesign/lld/taskscheduler/ScheduledTask.java) · [TaskSchedulerDemo.java](./src/main/java/com/systemdesign/lld/taskscheduler/TaskSchedulerDemo.java) · [TaskSchedulerService.java](./src/main/java/com/systemdesign/lld/taskscheduler/TaskSchedulerService.java) |
| Local test | [TaskSchedulerTest.java](./src/test/java/com/systemdesign/lld/taskscheduler/TaskSchedulerTest.java) |

</details>

---

## Quickstart

[Code Implementation](https://algomaster.io/learn/low-level-design/design-task-scheduler#4-code-implementation) · [Run and Test](https://algomaster.io/learn/low-level-design/design-task-scheduler#5-run-and-test)

The solved demo starts ten workers and sleeps for six seconds despite printing ten seconds. The single-worker priority example belongs to the exercise.

From this folder, run the local check for **one-time and recurring execution** and then the course demo with JDK 25.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.lld.taskscheduler.TaskSchedulerTest
java -cp "$classes" com.systemdesign.lld.taskscheduler.TaskSchedulerDemo
```

<details>
<summary>Sample output from one run</summary>

```text
Passed — One-time and recurring execution

Started 10 worker threads
Scheduling tasks...
Scheduler is running. Waiting for tasks to execute... (Demo will run for 10 seconds)
[Scheduler-Worker-1] Task 'This is a one-time task.' started
[13:04:35] This is a one-time task.
[Scheduler-Worker-1] Task 'This is a one-time task.' completed
[Scheduler-Worker-4] Task 'This is a recurring task.' started
[13:04:36] This is a recurring task.
[Scheduler-Worker-4] Task 'This is a recurring task.' completed
[Scheduler-Worker-6] Task 'DataBackupTask' started
[13:04:37] Starting backup: /data/source -> /data/backup
[Scheduler-Worker-7] Task 'This is a recurring task.' started
[13:04:38] This is a recurring task.
[Scheduler-Worker-7] Task 'This is a recurring task.' completed
[13:04:39] Backup completed: /data/source -> /data/backup
[Scheduler-Worker-6] Task 'DataBackupTask' completed
Scheduler shut down.
```

</details>

---

## Concurrency and Thread Safety

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-task-scheduler#6-concurrency-and-thread-safety)

The queue lock coordinates insertion and removal. Wake the waiting worker when an earlier deadline arrives. Do not hold the queue lock while running the task.

<details>
<summary>Concurrency snippets · read in context</summary>

```java
synchronized (queueLock) {
    while (running) {
        if (taskQueue.isEmpty()) { queueLock.wait(); continue; }
        ScheduledTask next = taskQueue.peek();
        long delayMs = Duration.between(
            LocalDateTime.now(), next.getNextExecutionTime()).toMillis();
        if (delayMs <= 0) {

            task = taskQueue.poll();
            break;
        }
        queueLock.wait(delayMs);
    }
}
```

```java
public String schedule(Task task, SchedulingStrategy strategy) {
    ScheduledTask scheduledTask = new ScheduledTask(
        task, strategy, sequenceCounter.getAndIncrement());
    synchronized (queueLock) {
        taskQueue.add(scheduledTask);
        queueLock.notifyAll();
    }
    return scheduledTask.getId();
}
```

```java
public String schedule(Task task, SchedulingStrategy strategy) {
    ScheduledTask scheduledTask = new ScheduledTask(
        task, strategy, sequenceCounter.getAndIncrement());
    synchronized (queueLock) {

        if (!running) {
            throw new TaskSchedulerException("Scheduler is not running");
        }
        taskQueue.add(scheduledTask);
        queueLock.notifyAll();
    }
    return scheduledTask.getId();
}
```

</details>

---

## Extensions

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-task-scheduler#7-extensions)

These are follow-up snippets from the lesson. They assume the surrounding classes and stay separate from the runnable demo.

<details>
<summary>Cron-Based and Calendar Schedules</summary>

```java
class CronSchedulingStrategy implements SchedulingStrategy {
    private final CronExpression cron;

    public CronSchedulingStrategy(String expression) {
        this.cron = CronExpression.parse(expression);
    }

    @Override
    public Optional<LocalDateTime> getNextExecutionTime(LocalDateTime lastExecutionTime) {
        LocalDateTime base = (lastExecutionTime != null)
            ? lastExecutionTime : LocalDateTime.now();
        return Optional.of(cron.nextAfter(base));
    }
}
```

</details>

<details>
<summary>Task Priorities and Preemption</summary>

```java
@Override
public int compareTo(ScheduledTask other) {
    if (this.nextExecutionTime == null) return 1;
    if (other.nextExecutionTime == null) return -1;
    int timeCompare = this.nextExecutionTime.compareTo(other.nextExecutionTime);
    if (timeCompare != 0) return timeCompare;

    int prioCompare = Integer.compare(other.priority, this.priority);
    if (prioCompare != 0) return prioCompare;
    return Long.compare(this.sequenceNumber, other.sequenceNumber);
}
```

</details>

<details>
<summary>Retry With Exponential Backoff</summary>

```java
} catch (Exception e) {
    scheduledTask.setStatus(TaskStatus.FAILED);
    notifyObserversFailed(scheduledTask, e);
    if (scheduledTask.getAttempts() < MAX_ATTEMPTS) {
        long backoffMs = (long) (BASE_DELAY_MS * Math.pow(2, scheduledTask.getAttempts()));
        scheduledTask.incrementAttempts();
        scheduledTask.setNextExecutionTime(LocalDateTime.now().plusNanos(backoffMs * 1_000_000));
        synchronized (queueLock) { taskQueue.add(scheduledTask); queueLock.notifyAll(); }
        return;
    }
}
```

</details>

<details>
<summary>Persistence and Durability Across Restarts</summary>

```java
interface TaskRepository {
    void save(ScheduledTask task);
    void delete(String taskId);
    List<ScheduledTask> loadPending();
}

repository.save(scheduledTask);
synchronized (queueLock) { taskQueue.add(scheduledTask); queueLock.notifyAll(); }

for (ScheduledTask t : repository.loadPending()) taskQueue.add(t);
```

</details>
