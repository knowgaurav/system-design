package com.systemdesign.lld.meetings;

import com.systemdesign.lld.meetings.concurrency.ConcurrencyDemo;
import com.systemdesign.lld.meetings.enums.MeetingStatus;
import com.systemdesign.lld.meetings.enums.RoomType;
import com.systemdesign.lld.meetings.models.Meeting;
import com.systemdesign.lld.meetings.models.Room;
import com.systemdesign.lld.meetings.models.TimeSlot;
import com.systemdesign.lld.meetings.models.User;
import com.systemdesign.lld.meetings.observers.CalendarNotificationObserver;
import com.systemdesign.lld.meetings.observers.EmailNotificationObserver;
import com.systemdesign.lld.meetings.strategies.BestFitStrategy;
import com.systemdesign.lld.meetings.strategies.FirstAvailableStrategy;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Map;
import java.util.Set;

public final class MeetingSchedulerTest {
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        run("roomAndGuestConflicts", MeetingSchedulerTest::roomAndGuestConflicts);
        run("adjacentMeetings", MeetingSchedulerTest::adjacentMeetings);
        run("capacity", MeetingSchedulerTest::capacity);
        run("atomicSeries", MeetingSchedulerTest::atomicSeries);
        run("bufferAndWaitlist", MeetingSchedulerTest::bufferAndWaitlist);
        run("bookingRace", ConcurrencyDemo::bookingRace);
        run("calendarDelivery", MeetingSchedulerTest::calendarDelivery);
        System.out.printf("Results: %d passed, %d failed%n", passed, failed);
        if (failed != 0) {
            throw new AssertionError(failed + " test(s) failed");
        }
    }

    private static void run(String name, Runnable test) {
        try {
            test.run();
            passed++;
            System.out.println("  [PASS] " + name);
        } catch (AssertionError | RuntimeException failure) {
            failed++;
            System.err.println("  [FAIL] " + name);
            failure.printStackTrace();
        }
    }

    private static void roomAndGuestConflicts() {
        var scheduler = new MeetingScheduler(Map.of("A", 5, "B", 2));
        var start = Instant.EPOCH;
        var meeting = scheduler.schedule(Set.of("M", "R"), start, start.plusSeconds(600));
        if (!(meeting.room().equals("B"))) {
            throw new AssertionError("meeting.room().equals(\"B\")");
        }
        assertThrows(
                IllegalStateException.class,
                () -> scheduler.schedule(Set.of("R"), start, start.plusSeconds(60)));
        if (!(scheduler.schedule(Set.of("Z"), start, start.plusSeconds(60)).room().equals("A"))) {
            throw new AssertionError(
                    "scheduler.schedule(Set.of(\"Z\"),start,start.plusSeconds(60)).room().equals(\"A\")");
        }
    }

    private static void adjacentMeetings() {
        var scheduler = new MeetingScheduler(Map.of("X", 1));
        var start = Instant.EPOCH;
        var first = scheduler.schedule(Set.of("M"), start, start.plusSeconds(10));
        scheduler.schedule(Set.of("M"), first.end(), start.plusSeconds(20));
        if (!(scheduler.agenda("M").size() == 2)) {
            throw new AssertionError("scheduler.agenda(\"M\").size()==2");
        }
        if (!(scheduler.cancel(first.id()))) {
            throw new AssertionError("scheduler.cancel(first.id())");
        }
    }

    private static void capacity() {
        var scheduler = new MeetingScheduler(Map.of("A", 1));
        var day = Instant.EPOCH;
        assertThrows(
                IllegalStateException.class,
                () -> scheduler.schedule(Set.of("A", "B"), day, day.plusSeconds(10)));
        assertThrows(
                IllegalArgumentException.class, () -> scheduler.schedule(Set.of("A"), day, day));
        if (!(scheduler.agenda("A").isEmpty())) {
            throw new AssertionError("scheduler.agenda(\"A\").isEmpty()");
        }
    }

    private static void assertThrows(Class<? extends RuntimeException> type, Runnable operation) {
        try {
            operation.run();
        } catch (RuntimeException error) {
            if (type.isInstance(error)) {
                return;
            }
            throw new AssertionError("Expected " + type.getSimpleName(), error);
        }
        throw new AssertionError("Expected " + type.getSimpleName());
    }

    private static void atomicSeries() {
        var s = new MeetingScheduler(Map.of("A", 3));
        var start = Instant.EPOCH;
        s.schedule(Set.of("A"), start.plusSeconds(30), start.plusSeconds(40));
        var r =
                new MeetingScheduler.Request(
                        Set.of("B"), new TimeSlot(start, start.plusSeconds(10)), Set.of());
        assertThrows(IllegalStateException.class, () -> s.series(r, 2, Duration.ofSeconds(30)));
        check(s.agenda("B").isEmpty(), "s.agenda(\"B\").isEmpty()");
    }

    private static void bufferAndWaitlist() {
        var s = new MeetingScheduler(Map.of("A", 4));
        s.setup(Duration.ofSeconds(5), new BestFitStrategy());
        s.equip("A", Set.of("TV"));
        var now = Instant.EPOCH;
        var first = s.schedule(Set.of("M"), now, now.plusSeconds(10));
        assertThrows(
                IllegalStateException.class,
                () -> s.schedule(Set.of("R"), now.plusSeconds(10), now.plusSeconds(20)));
        s.waitForRoom(
                new MeetingScheduler.Request(
                        Set.of("R"), new TimeSlot(now, now.plusSeconds(10)), Set.of("TV")));
        check(
                s.release(first.id()).orElseThrow().attendees().contains("R"),
                "s.release(first.id()).orElseThrow().attendees().contains(\"R\")");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void calendarDelivery() {
        var room = new Room("A", 4, RoomType.HUDDLE);
        var scheduler = new MeetingScheduler(Map.of(room.id(), room.capacity()));
        scheduler.setup(Duration.ZERO, new FirstAvailableStrategy());
        var email = new ArrayList<Meeting>();
        var calendar = new ArrayList<Meeting>();
        scheduler.observe(new EmailNotificationObserver(email::add));
        scheduler.observe(new CalendarNotificationObserver(calendar::add));
        var guest = new User("Lee");
        var request =
                new MeetingScheduler.Request(
                        Set.of(guest.name()),
                        new TimeSlot(Instant.EPOCH, Instant.EPOCH.plusSeconds(60)),
                        Set.of());
        var meetings = scheduler.series(request, 2, Duration.ofDays(1));
        check(
                email.equals(meetings) && calendar.equals(meetings),
                "email.equals(meetings)&&calendar.equals(meetings)");
        var id = meetings.getFirst().id();
        check(
                scheduler.status(id) == MeetingStatus.BOOKED,
                "scheduler.status(id)==MeetingStatus.BOOKED");
        check(
                scheduler.cancel(id) && scheduler.status(id) == MeetingStatus.CANCELLED,
                "scheduler.cancel(id)&&scheduler.status(id)==MeetingStatus.CANCELLED");
    }
}
