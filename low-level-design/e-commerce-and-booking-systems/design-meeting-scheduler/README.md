# Design Meeting Scheduler

> **Track** Low-Level Design · **Stack** Java 25 · **Key concepts** Calendar conflicts, room capacity

Schedule a meeting in the smallest available room that fits everyone and query each attendee’s agenda.

← [Back to Low-Level Design](../../README.md)

## Design Overview

```mermaid
classDiagram
    direction TB
    class MeetingSchedulerDemo {
        +main()
    }
    class MeetingScheduler {
        +schedule()
        +cancel()
        +agenda()
        +setup()
    }
    class TimeSlot
    class BestFitStrategy {
        +order()
    }
    class Meeting {
        +overlaps()
    }
    class EmailNotificationObserver {
        +onEvent()
    }
    class CalendarNotificationObserver {
        +onEvent()
    }
    class MeetingStatus
    MeetingSchedulerDemo ..> MeetingScheduler
    MeetingSchedulerDemo ..> TimeSlot
    MeetingScheduler ..> TimeSlot
    MeetingScheduler ..> BestFitStrategy
    MeetingScheduler ..> Meeting
    MeetingScheduler ..> MeetingStatus
    EmailNotificationObserver ..> Meeting
    CalendarNotificationObserver ..> Meeting
```

### Rules and scope

Both the room and every participant must be free. Intervals can touch at an endpoint. Cancelling removes the meeting from all agendas.

## Complexity and Trade-offs

Scheduling scans all meetings and rooms, plus set intersections for overlapping times. A single schedule avoids duplicating meetings across separate calendars.

## Extensions

Equipment filters, recurring series, room turnaround time and waitlist promotion.

Each occurrence scans rooms and the current calendar. Buffers apply only to rooms. The oldest eligible request is promoted first.

## Concurrency and Thread Safety

A series reserves every occurrence under one lock. Any conflict rolls back earlier occurrences. A cancellation can promote a waiting group atomically.

## Test Coverage

- **Behavior**  [`roomAndGuestConflicts`](./src/test/java/com/systemdesign/lld/meetings/MeetingSchedulerTest.java), [`adjacentMeetings`](./src/test/java/com/systemdesign/lld/meetings/MeetingSchedulerTest.java), [`capacity`](./src/test/java/com/systemdesign/lld/meetings/MeetingSchedulerTest.java), [`atomicSeries`](./src/test/java/com/systemdesign/lld/meetings/MeetingSchedulerTest.java), [`bufferAndWaitlist`](./src/test/java/com/systemdesign/lld/meetings/MeetingSchedulerTest.java), [`calendarDelivery`](./src/test/java/com/systemdesign/lld/meetings/MeetingSchedulerTest.java)
- **Concurrency**  [`bookingRace`](./src/main/java/com/systemdesign/lld/meetings/concurrency/ConcurrencyDemo.java)

## Project Layout

**Entry points**

- [`MeetingScheduler.java`](./src/main/java/com/systemdesign/lld/meetings/MeetingScheduler.java)
- [`MeetingSchedulerDemo.java`](./src/main/java/com/systemdesign/lld/meetings/MeetingSchedulerDemo.java)

**concurrency**

- [`ConcurrencyDemo.java`](./src/main/java/com/systemdesign/lld/meetings/concurrency/ConcurrencyDemo.java)

**enums**

- [`MeetingStatus.java`](./src/main/java/com/systemdesign/lld/meetings/enums/MeetingStatus.java)
- [`RoomType.java`](./src/main/java/com/systemdesign/lld/meetings/enums/RoomType.java)

**exceptions**

- [`MeetingSchedulerException.java`](./src/main/java/com/systemdesign/lld/meetings/exceptions/MeetingSchedulerException.java)

**models**

- [`Meeting.java`](./src/main/java/com/systemdesign/lld/meetings/models/Meeting.java)
- [`Room.java`](./src/main/java/com/systemdesign/lld/meetings/models/Room.java)
- [`TimeSlot.java`](./src/main/java/com/systemdesign/lld/meetings/models/TimeSlot.java)
- [`User.java`](./src/main/java/com/systemdesign/lld/meetings/models/User.java)

**observers**

- [`CalendarNotificationObserver.java`](./src/main/java/com/systemdesign/lld/meetings/observers/CalendarNotificationObserver.java)
- [`EmailNotificationObserver.java`](./src/main/java/com/systemdesign/lld/meetings/observers/EmailNotificationObserver.java)
- [`MeetingObserver.java`](./src/main/java/com/systemdesign/lld/meetings/observers/MeetingObserver.java)

**strategies**

- [`BestFitStrategy.java`](./src/main/java/com/systemdesign/lld/meetings/strategies/BestFitStrategy.java)
- [`FirstAvailableStrategy.java`](./src/main/java/com/systemdesign/lld/meetings/strategies/FirstAvailableStrategy.java)
- [`RoomSelectionStrategy.java`](./src/main/java/com/systemdesign/lld/meetings/strategies/RoomSelectionStrategy.java)

**tests**

- [`MeetingSchedulerTest.java`](./src/test/java/com/systemdesign/lld/meetings/MeetingSchedulerTest.java)

## Quickstart

From the project directory, run these commands with JDK 25.

```bash
javac -Xlint:all -Werror -d out $(find src -name '*.java')
java -cp out com.systemdesign.lld.meetings.MeetingSchedulerTest
java -cp out com.systemdesign.lld.meetings.MeetingSchedulerDemo
java -cp out com.systemdesign.lld.meetings.concurrency.ConcurrencyDemo
```

### Verified Output

```text
  [PASS] roomAndGuestConflicts
  [PASS] adjacentMeetings
  [PASS] capacity
  [PASS] atomicSeries
  [PASS] bufferAndWaitlist
  [PASS] bookingRace
  [PASS] calendarDelivery
Results: 7 passed, 0 failed
[Meeting[id=1, room=Main, attendees=[A], start=1970-01-01T00:00:00Z, end=1970-01-01T00:15:00Z], Meeting[id=2, room=Main, attendees=[A], start=1970-01-08T00:00:00Z, end=1970-01-08T00:15:00Z]]
Verified bookingRace
```
