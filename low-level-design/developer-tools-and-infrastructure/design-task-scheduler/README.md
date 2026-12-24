# Design Task Scheduler

> **Track** Low-Level Design · **Stack** Java 25 · **Key concepts** Deadline heap, batch execution

Schedule named jobs, run priority workers and recover pending work. The manual polling API also supports one-shot callbacks.

← [Back to Low-Level Design](../../README.md)

## Design Overview

```mermaid
classDiagram
    direction TB
    class TaskSchedulerDemo {
        +main()
    }
    class DurableQueue {
        +bind()
        +observe()
        +add()
        +cancel()
    }
    class TaskSchedulerService {
        +schedule()
        +cancel()
        +next()
        +runDue()
    }
    class OneTimeSchedulingStrategy {
        +next()
        +encoded()
    }
    class Cron {
        +next()
        +encoded()
    }
    class PrintMessageTask {
        +run()
    }
    class LoggingObserver {
        +onEvent()
    }
    class SchedulingStrategy
    TaskSchedulerDemo ..> DurableQueue
    TaskSchedulerDemo ..> TaskSchedulerService
    TaskSchedulerDemo ..> OneTimeSchedulingStrategy
    TaskSchedulerDemo ..> Cron
    TaskSchedulerDemo ..> PrintMessageTask
    TaskSchedulerDemo ..> LoggingObserver
    DurableQueue ..> SchedulingStrategy
    TaskSchedulerService ..> DurableQueue
    TaskSchedulerService ..> SchedulingStrategy
    OneTimeSchedulingStrategy ..|> SchedulingStrategy
    Cron ..|> SchedulingStrategy
    SchedulingStrategy ..> OneTimeSchedulingStrategy
    SchedulingStrategy ..> Cron
```

### Rules and scope

The basic scheduler runs equal deadlines in submission order within a batch. The durable queue prioritizes eligible jobs and breaks ties by deadline and sequence. Jobs scheduled by callbacks wait for the next poll. A failing job is reported by ID and the batch continues.

## Complexity and Trade-offs

Inserting into the basic heap of N jobs costs O(log N). Cancellation scans O(N) jobs. Callbacks run outside the queue lock. The durable queue scans eligible jobs in O(N) time to choose the highest priority. It stores O(N) task records.

## Extensions

One-shot and fixed-rate jobs, UTC cron rules, calendar recurrence, priorities, cooperative preemption, retry and disk recovery.

The durable queue stores action names and retry counters in an atomic file replacement. Rebind the actions on restart. A crash after a side effect and before saving may repeat it. Cron accepts wildcards, single values and step values in UTC.

## Concurrency and Thread Safety

The service exposes two scheduling modes. Use `schedule` with `runDue` for manual batches. Use `submit` with `initialize` for priority workers and `shutdown` to stop polling. Each submitted action has a unique name. The worker queue owns its pending heap and running IDs. Multiple workers may poll, but a job is claimed only once. Shutdown and submission use the same lock. Interrupted work can be returned to the heap by a cooperative worker.

## Test Coverage

- **Behavior**  [`deadlineOrder`](./src/test/java/com/systemdesign/lld/taskscheduler/TaskSchedulerTest.java), [`batchIsolation`](./src/test/java/com/systemdesign/lld/taskscheduler/TaskSchedulerTest.java), [`cancelOnce`](./src/test/java/com/systemdesign/lld/taskscheduler/TaskSchedulerTest.java), [`retryPriorityAndShutdown`](./src/test/java/com/systemdesign/lld/taskscheduler/TaskSchedulerTest.java), [`recoverAndResume`](./src/test/java/com/systemdesign/lld/taskscheduler/TaskSchedulerTest.java), [`backupContents`](./src/test/java/com/systemdesign/lld/taskscheduler/TaskSchedulerTest.java), [`serviceWorkerLifecycle`](./src/test/java/com/systemdesign/lld/taskscheduler/TaskSchedulerTest.java)
- **Concurrency**  [`singleClaim`](./src/main/java/com/systemdesign/lld/taskscheduler/concurrency/ConcurrencyDemo.java)

## Project Layout

**Entry points**

- [`ScheduledTask.java`](./src/main/java/com/systemdesign/lld/taskscheduler/ScheduledTask.java)
- [`TaskSchedulerDemo.java`](./src/main/java/com/systemdesign/lld/taskscheduler/TaskSchedulerDemo.java)
- [`TaskSchedulerService.java`](./src/main/java/com/systemdesign/lld/taskscheduler/TaskSchedulerService.java)

**concurrency**

- [`ConcurrencyDemo.java`](./src/main/java/com/systemdesign/lld/taskscheduler/concurrency/ConcurrencyDemo.java)

**enums**

- [`TaskStatus.java`](./src/main/java/com/systemdesign/lld/taskscheduler/enums/TaskStatus.java)

**exceptions**

- [`TaskSchedulerException.java`](./src/main/java/com/systemdesign/lld/taskscheduler/exceptions/TaskSchedulerException.java)

**extensions**

- [`Cron.java`](./src/main/java/com/systemdesign/lld/taskscheduler/extensions/Cron.java)
- [`DurableQueue.java`](./src/main/java/com/systemdesign/lld/taskscheduler/extensions/DurableQueue.java)

**observers**

- [`LoggingObserver.java`](./src/main/java/com/systemdesign/lld/taskscheduler/observers/LoggingObserver.java)
- [`TaskExecutionObserver.java`](./src/main/java/com/systemdesign/lld/taskscheduler/observers/TaskExecutionObserver.java)

**strategies**

- [`OneTimeSchedulingStrategy.java`](./src/main/java/com/systemdesign/lld/taskscheduler/strategies/OneTimeSchedulingStrategy.java)
- [`RecurringSchedulingStrategy.java`](./src/main/java/com/systemdesign/lld/taskscheduler/strategies/RecurringSchedulingStrategy.java)
- [`SchedulingStrategy.java`](./src/main/java/com/systemdesign/lld/taskscheduler/strategies/SchedulingStrategy.java)

**tasks**

- [`DataBackupTask.java`](./src/main/java/com/systemdesign/lld/taskscheduler/tasks/DataBackupTask.java)
- [`PrintMessageTask.java`](./src/main/java/com/systemdesign/lld/taskscheduler/tasks/PrintMessageTask.java)
- [`Task.java`](./src/main/java/com/systemdesign/lld/taskscheduler/tasks/Task.java)

**tests**

- [`TaskSchedulerTest.java`](./src/test/java/com/systemdesign/lld/taskscheduler/TaskSchedulerTest.java)

## Quickstart

From the project directory, run these commands with JDK 25.

```bash
javac -Xlint:all -Werror -d out $(find src -name '*.java')
java -cp out com.systemdesign.lld.taskscheduler.TaskSchedulerTest
java -cp out com.systemdesign.lld.taskscheduler.TaskSchedulerDemo
java -cp out com.systemdesign.lld.taskscheduler.concurrency.ConcurrencyDemo
```

### Verified Output

```text
  [PASS] deadlineOrder
  [PASS] batchIsolation
  [PASS] cancelOnce
  [PASS] retryPriorityAndShutdown
  [PASS] recoverAndResume
  [PASS] singleClaim
  [PASS] backupContents
worker
worker
  [PASS] serviceWorkerLifecycle
Results: 8 passed, 0 failed
Generating report
report COMPLETED
Scheduled again = 1
Optional[1970-01-05T08:00:00Z]
Sending urgent alert
alert COMPLETED
Archiving reports
archive COMPLETED
Sending summary
summary COMPLETED
Verified singleClaim
```
