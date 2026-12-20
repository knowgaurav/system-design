package com.systemdesign.lld.meetings;

import com.systemdesign.lld.meetings.enums.MeetingStatus;
import com.systemdesign.lld.meetings.exceptions.MeetingSchedulerException;
import com.systemdesign.lld.meetings.models.Meeting;
import com.systemdesign.lld.meetings.models.TimeSlot;
import com.systemdesign.lld.meetings.observers.MeetingObserver;
import com.systemdesign.lld.meetings.strategies.BestFitStrategy;
import com.systemdesign.lld.meetings.strategies.RoomSelectionStrategy;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Schedule a meeting in the smallest available room that fits everyone and query each attendee’s
 * agenda.
 */
public final class MeetingScheduler {
    private final Map<String, Integer> rooms;
    private final Map<Long, Meeting> meetings = new HashMap<>();
    private long sequence;

    public MeetingScheduler(Map<String, Integer> capacities) {
        rooms = Map.copyOf(capacities);
    }

    public synchronized Meeting schedule(Set<String> attendees, Instant start, Instant end) {
        return reserve(attendees, start, end, Set.of());
    }

    private Meeting reserve(
            Set<String> attendees, Instant start, Instant end, Set<String> required) {
        Set<String> guests = Set.copyOf(attendees);
        if (guests.isEmpty() || !start.isBefore(end)) {
            throw new IllegalArgumentException("Invalid meeting");
        }
        Set<String> busy = new HashSet<>();
        for (var meeting : meetings.values()) {
            if (meeting.overlaps(start.minus(buffer), end.plus(buffer))) {
                busy.add(meeting.room());
            }
            if (!meeting.overlaps(start, end)) {
                continue;
            }
            if (!Collections.disjoint(guests, meeting.attendees())) {
                throw new IllegalStateException("Attendee unavailable");
            }
            busy.add(meeting.room());
        }
        String room =
                rooms.keySet().stream()
                        .filter(
                                r ->
                                        equipment.getOrDefault(r, Set.of()).containsAll(required)
                                                && !busy.contains(r)
                                                && rooms.get(r) >= guests.size())
                        .min(policy.order(rooms))
                        .orElseThrow(() -> new IllegalStateException("No free room"));
        Meeting meeting = new Meeting(++sequence, room, guests, start, end);
        meetings.put(sequence, meeting);
        return meeting;
    }

    public synchronized boolean cancel(long id) {
        if (meetings.remove(id) == null) {
            return false;
        }
        cancelled.add(id);
        return true;
    }

    public synchronized List<Meeting> agenda(String user) {
        return meetings.values().stream()
                .filter(m -> m.attendees().contains(user))
                .sorted(Comparator.comparing(Meeting::start))
                .toList();
    }

    private Duration buffer = Duration.ZERO;
    private final Map<String, Set<String>> equipment = new HashMap<>();
    private final List<Request> waiting = new ArrayList<>();
    private final List<MeetingObserver> observers = new CopyOnWriteArrayList<>();
    private RoomSelectionStrategy policy = new BestFitStrategy();

    public record Request(Set<String> guests, TimeSlot slot, Set<String> needs) {
        public Request {
            guests = Set.copyOf(guests);
            needs = Set.copyOf(needs);
        }
    }

    public synchronized void setup(Duration gap, RoomSelectionStrategy policy) {
        if (gap.isNegative() || !meetings.isEmpty()) {
            throw new IllegalArgumentException();
        }
        buffer = gap;
        this.policy = policy;
    }

    public synchronized void equip(String id, Set<String> features) {
        if (!rooms.containsKey(id)) {
            throw new MeetingSchedulerException("Unknown room");
        }
        equipment.put(id, Set.copyOf(features));
    }

    public void observe(MeetingObserver listener) {
        observers.add(listener);
    }

    public List<Meeting> series(Request r, int count, Duration every) {
        if (count < 1 || !every.isPositive()) {
            throw new IllegalArgumentException();
        }
        List<Meeting> booked = new ArrayList<>();
        synchronized (this) {
            try {
                for (int i = 0; i < count; i++) {
                    Duration delta = every.multipliedBy(i);
                    booked.add(
                            reserve(
                                    r.guests,
                                    r.slot.from().plus(delta),
                                    r.slot.until().plus(delta),
                                    r.needs));
                }
            } catch (RuntimeException conflict) {
                booked.forEach(m -> meetings.remove(m.id()));
                throw conflict;
            }
        }
        booked.forEach(m -> observers.forEach(o -> o.onEvent(m)));
        return List.copyOf(booked);
    }

    public synchronized void waitForRoom(Request request) {
        if (request.guests.isEmpty()) {
            throw new IllegalArgumentException();
        }
        waiting.add(request);
    }

    public synchronized Optional<Meeting> release(long id) {
        if (!cancel(id)) {
            return Optional.empty();
        }
        var iterator = waiting.iterator();
        while (iterator.hasNext()) {
            var r = iterator.next();
            try {
                var booking = reserve(r.guests, r.slot.from(), r.slot.until(), r.needs);
                iterator.remove();
                return Optional.of(booking);
            } catch (IllegalStateException conflict) {
                continue;
            }
        }
        return Optional.empty();
    }

    private final Set<Long> cancelled = new HashSet<>();

    public synchronized MeetingStatus status(long id) {
        if (meetings.containsKey(id)) {
            return MeetingStatus.BOOKED;
        }
        if (cancelled.contains(id)) {
            return MeetingStatus.CANCELLED;
        }
        throw new MeetingSchedulerException("Unknown meeting");
    }
}
