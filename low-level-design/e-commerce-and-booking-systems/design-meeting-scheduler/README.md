# Design Meeting Scheduler

> **Track** Low-Level Design · **Stack** Java 25 · **Key Concepts** `Time intervals`, `Room selection`, `Recurrence`, `Observer`

`MeetingScheduler` tracks rooms, meetings and each room’s calendar. `RoomSelectionStrategy` selects among available rooms. `MeetingObserver` separates calendar and email updates from booking.

← [Back to Low-Level Design](../../README.md) · [AlgoMaster · 3.2 Full Class Diagram](https://algomaster.io/learn/low-level-design/design-meeting-room-scheduler#3-2-full-class-diagram)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

---

## Interview Revision

**Walkthrough**  A meeting ends at 11 and the next starts at 11. The intervals can touch. A ten-minute turnaround buffer makes that room unavailable until 11:10.

**Trace the demo** · [MeetingSchedulerDemo](./src/main/java/com/systemdesign/lld/meetings/MeetingSchedulerDemo.java)

After cancellation, Everest appears in the available rooms for 09:00–10:00. Charlie’s retrospective can reuse that interval.

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **How do you detect overlapping meetings?** | Each meeting must start before the other one ends for the two to overlap. Check room availability and participant conflicts before committing. |
| **When does best fit help?** | If three people can use a four-seat room or a twenty-seat room, `BestFitStrategy` preserves the larger room. `FirstAvailableStrategy` may return sooner. |
| **What if one recurring occurrence conflicts?** | Establish whether the series is all-or-nothing. For an atomic series, validate every occurrence together and send invitations only after successful booking. |
| **How do room amenities affect selection?** | Filter rooms by required equipment and capacity before applying the selection strategy. A smaller room without the requested projector is ineligible. |

---

## Design Overview

The diagram follows the course model. The [project layout](#project-layout) maps it to Java files.

```mermaid
classDiagram
    direction TB
    class MeetingStatus {
        <<enumeration>>
        SCHEDULED
        CANCELLED
        COMPLETED
    }

    class RoomType {
        <<enumeration>>
        CONFERENCE
        BOARD_ROOM
        HUDDLE_SPACE
    }

    class MeetingSchedulerException {
        +MeetingSchedulerException(String message)
    }

    class User {
        -String id
        -String name
        -String email
    }

    class Room {
        -String id
        -String name
        -RoomType roomType
        -int capacity
    }

    class TimeSlot {
        -datetime startTime
        -datetime endTime
        +overlaps(TimeSlot other) boolean
    }

    class Meeting {
        -String id
        -String subject
        -User organizer
        -List~User~ participants
        -Room room
        -TimeSlot timeSlot
        -MeetingStatus status
        +cancel()
        +complete()
    }

    class RoomSelectionStrategy {
        <<interface>>
        +selectRoom(List~Room~ availableRooms, int requiredCapacity) Room
    }

    class MeetingObserver {
        <<interface>>
        +onMeetingScheduled(Meeting meeting)
        +onMeetingCancelled(Meeting meeting)
    }

    class FirstAvailableStrategy {
        +selectRoom(List~Room~ availableRooms, int requiredCapacity) Room
    }

    class BestFitStrategy {
        +selectRoom(List~Room~ availableRooms, int requiredCapacity) Room
    }

    class EmailNotificationObserver {
        +onMeetingScheduled(Meeting meeting)
        +onMeetingCancelled(Meeting meeting)
    }

    class CalendarNotificationObserver {
        +onMeetingScheduled(Meeting meeting)
        +onMeetingCancelled(Meeting meeting)
    }

    class MeetingScheduler {
        -MeetingScheduler instance
        -Map~String, Room~ rooms
        -Map~String, Meeting~ meetings
        -Map#60;String, List#60;Meeting#62;#62; roomMeetings
        -List~MeetingObserver~ observers
        -RoomSelectionStrategy strategy
        +getInstance() MeetingScheduler
        +addRoom(Room room)
        +scheduleMeeting(...) Meeting
        +cancelMeeting(String meetingId)
        +getAvailableRooms(TimeSlot timeSlot, int requiredCapacity) List~Room~
    }

    Meeting --> MeetingStatus : tracks
    Room --> RoomType : categorized by
    Meeting --> User : organizer + participants
    Meeting --> Room : held in
    Meeting --> TimeSlot : occurs during
    RoomSelectionStrategy <|.. FirstAvailableStrategy
    RoomSelectionStrategy <|.. BestFitStrategy
    MeetingObserver <|.. EmailNotificationObserver
    MeetingObserver <|.. CalendarNotificationObserver
    MeetingScheduler *-- Meeting : manages
    MeetingScheduler *-- Room : manages
    MeetingScheduler --> RoomSelectionStrategy : uses
    MeetingScheduler --> MeetingObserver : notifies
    MeetingScheduler --> MeetingSchedulerException : throws
```

## Complexity Analysis

| Operation | Time | Extra space | Assumptions |
|---|---|---|---|
| Check a room | $O(M)$ | $O(1)$ | Scan M booked intervals for the room. |
| Select the smallest fit | $O(R)$ | $O(1)$ | Compare capacities of R eligible rooms. |

---

## Project Layout

```text
design-meeting-scheduler/
├── README.md
└── src/
    ├── main/java/com/systemdesign/lld/meetings/
    │   ├── enums/
    │   │   ├── MeetingStatus.java                 # SCHEDULED, CANCELLED, COMPLETED
    │   │   └── RoomType.java                      # CONFERENCE, BOARD_ROOM, HUDDLE_SPACE
    │   ├── exceptions/
    │   │   └── MeetingSchedulerException.java     # Scheduling failures
    │   ├── models/
    │   │   ├── Meeting.java                       # cancel(), complete()
    │   │   ├── Room.java                          # id, name, roomType, capacity
    │   │   ├── TimeSlot.java                      # overlaps()
    │   │   └── User.java                          # id, name, email
    │   ├── observers/
    │   │   ├── CalendarNotificationObserver.java  # onMeetingScheduled(), onMeetingCancelled()
    │   │   ├── EmailNotificationObserver.java     # onMeetingScheduled(), onMeetingCancelled()
    │   │   └── MeetingObserver.java               # onMeetingScheduled(), onMeetingCancelled()
    │   ├── strategies/
    │   │   ├── BestFitStrategy.java               # RoomSelectionStrategy · selectRoom()
    │   │   ├── FirstAvailableStrategy.java        # RoomSelectionStrategy · selectRoom()
    │   │   └── RoomSelectionStrategy.java         # selectRoom()
    │   ├── MeetingScheduler.java                  # addRoom(), scheduleMeeting()
    │   └── MeetingSchedulerDemo.java              # Run the course scenarios
    └── test/java/com/systemdesign/lld/meetings/
        └── MeetingSchedulerTest.java              # Adjacent slots and overlap
```

<details>
<summary>Browse source files</summary>

| Folder | Source files |
|---|---|
| `enums` | [MeetingStatus.java](./src/main/java/com/systemdesign/lld/meetings/enums/MeetingStatus.java) · [RoomType.java](./src/main/java/com/systemdesign/lld/meetings/enums/RoomType.java) |
| `exceptions` | [MeetingSchedulerException.java](./src/main/java/com/systemdesign/lld/meetings/exceptions/MeetingSchedulerException.java) |
| `models` | [Meeting.java](./src/main/java/com/systemdesign/lld/meetings/models/Meeting.java) · [Room.java](./src/main/java/com/systemdesign/lld/meetings/models/Room.java) · [TimeSlot.java](./src/main/java/com/systemdesign/lld/meetings/models/TimeSlot.java) · [User.java](./src/main/java/com/systemdesign/lld/meetings/models/User.java) |
| `observers` | [CalendarNotificationObserver.java](./src/main/java/com/systemdesign/lld/meetings/observers/CalendarNotificationObserver.java) · [EmailNotificationObserver.java](./src/main/java/com/systemdesign/lld/meetings/observers/EmailNotificationObserver.java) · [MeetingObserver.java](./src/main/java/com/systemdesign/lld/meetings/observers/MeetingObserver.java) |
| `strategies` | [BestFitStrategy.java](./src/main/java/com/systemdesign/lld/meetings/strategies/BestFitStrategy.java) · [FirstAvailableStrategy.java](./src/main/java/com/systemdesign/lld/meetings/strategies/FirstAvailableStrategy.java) · [RoomSelectionStrategy.java](./src/main/java/com/systemdesign/lld/meetings/strategies/RoomSelectionStrategy.java) |
| Main | [MeetingScheduler.java](./src/main/java/com/systemdesign/lld/meetings/MeetingScheduler.java) · [MeetingSchedulerDemo.java](./src/main/java/com/systemdesign/lld/meetings/MeetingSchedulerDemo.java) |
| Local test | [MeetingSchedulerTest.java](./src/test/java/com/systemdesign/lld/meetings/MeetingSchedulerTest.java) |

</details>

---

## Quickstart

[Code Implementation](https://algomaster.io/learn/low-level-design/design-meeting-room-scheduler#4-code-implementation) · [Run and Test](https://algomaster.io/learn/low-level-design/design-meeting-room-scheduler#5-run-and-test)

From this folder, run the local check for **adjacent slots and overlap** and then the course demo with JDK 25.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.lld.meetings.MeetingSchedulerTest
java -cp "$classes" com.systemdesign.lld.meetings.MeetingSchedulerDemo
```

<details>
<summary>Sample output from one run</summary>

```text
Passed — Adjacent slots and overlap

========== SCENARIO 1: Schedule Meeting (First Available) ==========
[Email] Meeting scheduled: "Sprint Planning" in Alps (09:00-10:00) organized by Alice
[Calendar] Meeting added to calendar: "Sprint Planning" in Alps (09:00-10:00)
Scheduled: Meeting{id=MTG-1, subject='Sprint Planning', room=Alps, time=09:00-10:00, status=SCHEDULED}

========== SCENARIO 2: Overlapping Slot (Another Room Available) ==========
[Email] Meeting scheduled: "Design Review" in Nook (09:30-11:00) organized by Bob
[Calendar] Meeting added to calendar: "Design Review" in Nook (09:30-11:00)
Scheduled: Meeting{id=MTG-2, subject='Design Review', room=Nook, time=09:30-11:00, status=SCHEDULED}

========== SCENARIO 3: Schedule Meeting (Best Fit) ==========
[Email] Meeting scheduled: "1-on-1 Sync" in Nook (11:00-12:00) organized by Alice
[Calendar] Meeting added to calendar: "1-on-1 Sync" in Nook (11:00-12:00)
Scheduled: Meeting{id=MTG-3, subject='1-on-1 Sync', room=Nook, time=11:00-12:00, status=SCHEDULED}

========== SCENARIO 4: Cancel Meeting ==========
[Email] Meeting cancelled: "Sprint Planning" in Alps was cancelled by Alice
[Calendar] Meeting removed from calendar: "Sprint Planning" in Alps
Meeting cancelled: Sprint Planning
Status: CANCELLED

========== SCENARIO 5: Check Available Rooms ==========
Available rooms for 09:00-10:00:
  - Alps (BOARD_ROOM, capacity: 20)
  - Everest (CONFERENCE, capacity: 10)

========== SCENARIO 6: Schedule in Freed Slot ==========
[Email] Meeting scheduled: "Retrospective" in Everest (09:00-10:00) organized by Charlie
[Calendar] Meeting added to calendar: "Retrospective" in Everest (09:00-10:00)
Scheduled: Meeting{id=MTG-4, subject='Retrospective', room=Everest, time=09:00-10:00, status=SCHEDULED}
```

</details>

---

## Concurrency and Thread Safety

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-meeting-room-scheduler#6-concurrency-and-thread-safety)

`scheduleMeeting` serializes the conflict check and insertion. Otherwise two organizers can each observe an empty room. Observer callbacks can run while the schedule changes.

<details>
<summary>Concurrency snippets · read in context</summary>

```java
public synchronized Meeting scheduleMeeting(String subject, User organizer,
                                             List<User> participants,
                                             TimeSlot timeSlot,
                                             int requiredCapacity) {

    List<Room> availableRooms = getAvailableRooms(timeSlot, requiredCapacity);
    Room selectedRoom = roomSelectionStrategy.selectRoom(
        availableRooms, requiredCapacity);
    if (selectedRoom == null) {
        throw new MeetingSchedulerException(
            "No available room found for capacity " + requiredCapacity
            + " during " + timeSlot);
    }

    String meetingId = "MTG-" + meetingCounter.incrementAndGet();
    Meeting meeting = new Meeting(meetingId, subject, organizer,
        participants, selectedRoom, timeSlot);
    meetings.put(meetingId, meeting);
    roomMeetings.get(selectedRoom.getId()).add(meeting);
    notifyMeetingScheduled(meeting);
    return meeting;
}
```

</details>

---

## Extensions

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-meeting-room-scheduler#7-extensions)

These are follow-up snippets from the lesson. They assume the surrounding classes and stay separate from the runnable demo.

<details>
<summary>Recurring Meetings</summary>

```java
enum RecurrencePattern {
    DAILY, WEEKLY, BIWEEKLY, MONTHLY
}
```

```java
class RecurringMeeting {
    private final String subject;
    private final User organizer;
    private final List<User> participants;
    private final int requiredCapacity;
    private final RecurrencePattern pattern;
    private final LocalTime startTime;
    private final LocalTime endTime;
    private final LocalDate startDate;
    private final LocalDate endDate;

    public List<TimeSlot> generateOccurrences() {
        List<TimeSlot> slots = new ArrayList<>();
        LocalDate current = startDate;
        while (!current.isAfter(endDate)) {
            slots.add(new TimeSlot(
                LocalDateTime.of(current, startTime),
                LocalDateTime.of(current, endTime)));
            current = switch (pattern) {
                case DAILY -> current.plusDays(1);
                case WEEKLY -> current.plusWeeks(1);
                case BIWEEKLY -> current.plusWeeks(2);
                case MONTHLY -> current.plusMonths(1);
            };
        }
        return slots;
    }
}
```

```java
public List<Meeting> scheduleRecurringMeeting(RecurringMeeting recurring) {
    List<Meeting> scheduled = new ArrayList<>();
    for (TimeSlot slot : recurring.generateOccurrences()) {
        Meeting meeting = scheduleMeeting(
            recurring.getSubject(), recurring.getOrganizer(),
            recurring.getParticipants(), slot, recurring.getRequiredCapacity());
        scheduled.add(meeting);
    }
    return scheduled;
}
```

</details>

<details>
<summary>Room Amenities and Equipment Filter</summary>

```java
enum Amenity {
    PROJECTOR, WHITEBOARD, VIDEO_CONFERENCING, PHONE, TV_SCREEN
}
```

```java
private final Set<Amenity> amenities;

public Room(String id, String name, RoomType roomType,
            int capacity, Set<Amenity> amenities) {
    this.id = id;
    this.name = name;
    this.roomType = roomType;
    this.capacity = capacity;
    this.amenities = Collections.unmodifiableSet(new HashSet<>(amenities));
}

public boolean hasAmenities(Set<Amenity> required) {
    return amenities.containsAll(required);
}
```

```java
public List<Room> getAvailableRooms(TimeSlot timeSlot, int requiredCapacity,
                                     Set<Amenity> requiredAmenities) {
    List<Room> available = new ArrayList<>();
    for (Room room : rooms.values()) {
        if (room.getCapacity() < requiredCapacity) continue;
        if (!room.hasAmenities(requiredAmenities)) continue;

        List<Meeting> existing = roomMeetings
            .getOrDefault(room.getId(), Collections.emptyList());
        boolean hasConflict = existing.stream()
            .anyMatch(m -> m.getTimeSlot().overlaps(timeSlot));
        if (!hasConflict) {
            available.add(room);
        }
    }
    return available;
}
```

</details>

<details>
<summary>Buffer Time Between Meetings</summary>

```java
private int bufferMinutes = 0;

public void setBufferMinutes(int minutes) {
    this.bufferMinutes = minutes;
}
```

```java
boolean hasConflict = existingMeetings.stream()
    .anyMatch(m -> {

        TimeSlot buffered = new TimeSlot(
            m.getTimeSlot().getStartTime().minusMinutes(bufferMinutes),
            m.getTimeSlot().getEndTime().plusMinutes(bufferMinutes));
        return buffered.overlaps(timeSlot);
    });
```

</details>

<details>
<summary>Meeting Waitlist</summary>

```java
class WaitlistRequest {
    private final String subject;
    private final User organizer;
    private final List<User> participants;
    private final TimeSlot timeSlot;
    private final int requiredCapacity;
    private final LocalDateTime requestedAt;

}
```

```java
private final List<WaitlistRequest> waitlist = new ArrayList<>();

public WaitlistRequest addToWaitlist(String subject, User organizer,
                                      List<User> participants,
                                      TimeSlot timeSlot, int requiredCapacity) {
    WaitlistRequest request = new WaitlistRequest(
        subject, organizer, participants, timeSlot,
        requiredCapacity, LocalDateTime.now());
    waitlist.add(request);
    System.out.println("Added to waitlist: " + subject);
    return request;
}
```

```java
private void processWaitlist() {
    List<WaitlistRequest> fulfilled = new ArrayList<>();
    for (WaitlistRequest req : waitlist) {
        List<Room> available = getAvailableRooms(
            req.getTimeSlot(), req.getRequiredCapacity());
        Room room = roomSelectionStrategy.selectRoom(
            available, req.getRequiredCapacity());
        if (room != null) {
            fulfilled.add(req);
            Meeting meeting = new Meeting(
                "MTG-" + meetingCounter.incrementAndGet(),
                req.getSubject(), req.getOrganizer(),
                req.getParticipants(), room, req.getTimeSlot());
            meetings.put(meeting.getId(), meeting);
            roomMeetings.get(room.getId()).add(meeting);
            notifyMeetingScheduled(meeting);
        }
    }
    waitlist.removeAll(fulfilled);
}
```

</details>
