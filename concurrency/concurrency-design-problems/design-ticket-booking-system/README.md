# Design Ticket Booking System

> **Track** Concurrency · **Stack** Java 25 · **Key concepts** Two-phase booking · Atomic groups

Hold a group for one user, then confirm it or release it. This in-memory example covers one event and assumes payment happens outside the lock.

← [Back to Concurrency](../../README.md)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

## Interview Revision

**Walkthrough**  Mira holds A1 and A2. A request for A2 and A3 fails as a unit. A3 stays available even after Mira confirms.

**Trace the demo** · [TicketBookingSystemDemo](./src/main/java/com/systemdesign/concurrency/ticketbookingsystem/TicketBookingSystemDemo.java) · [Verified output](#verified-output)

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **What happens at the exact deadline?** | The expiry sweep runs before confirmation. Equality expires the reservation. |
| **Why keep the hold ID after purchase?** | It correlates payment with the confirmed group. A repeated confirmation returns false and the original record remains queryable. |

## Design Overview

```mermaid
flowchart TD
    N0["Check whole group"] --> N1["Record deadline"] --> N2["Validate owner and time"] --> N3["Move to bookings"]
    N1 -->|Timeout or release| R["Return entire group"]
```

## Complexity Analysis

O(s log s) to rebuild availability for s seats, O(h) to sweep h holds on confirm or release and O(s) stored seats.

## Project Layout

Main and test sources share the package `com.systemdesign.concurrency.ticketbookingsystem`. Open the file links to follow the implementation.

| Root | Source | Responsibility |
|---|---|---|
| main | [Hold.java](./src/main/java/com/systemdesign/concurrency/ticketbookingsystem/Hold.java) | Keep a receipt for the immutable group of seats |
| main | [TicketBookingSystem.java](./src/main/java/com/systemdesign/concurrency/ticketbookingsystem/TicketBookingSystem.java) | Validate whole seat groups and record confirmations |
| main | [TicketBookingSystemDemo.java](./src/main/java/com/systemdesign/concurrency/ticketbookingsystem/TicketBookingSystemDemo.java) | Run the Design Ticket Booking System example |
| test | [TicketBookingSystemTest.java](./src/test/java/com/systemdesign/concurrency/ticketbookingsystem/TicketBookingSystemTest.java) | Exercise the cases listed under Test Coverage |

## Quickstart

Run from this problem directory with JDK 25. Compilation uses a temporary output directory.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -Xlint:all -Werror -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.concurrency.ticketbookingsystem.TicketBookingSystemTest
java -cp "$classes" com.systemdesign.concurrency.ticketbookingsystem.TicketBookingSystemDemo
```

### Verified Output

```text
Passed 2 checks for TicketBookingSystem
Confirmed = true
Free = [A3]
```

## Concurrency and Thread Safety

One event monitor protects expiration, group validation and transfer to the booking ledger. An expired ID cannot affect a newer hold for the same seats.

<details>
<summary>Review the implementation of TicketBookingSystem.confirmBooking</summary>

```java
public synchronized boolean confirmBooking(long id, String user) {
    expire(clock.getAsLong());
    Hold hold = holds.get(id);
    if (hold == null || !hold.user().equals(user)) return false;
    bookings.put(id, holds.remove(id));
    return true;
}
```

</details>

## Extensions

For large shows, index by seat and lock requested IDs in sorted order. Attach a fencing version to payment callbacks so a stale authorization can be refunded.

## Test Coverage

- [x] `oneWinnerForOverlappingGroups()` — Forty users compete over a shared middle seat. Exactly one whole group succeeds.
- [x] `expiryAndOwnership()` — Reject a different user and an expired receipt. Rebooking survives a stale release.
