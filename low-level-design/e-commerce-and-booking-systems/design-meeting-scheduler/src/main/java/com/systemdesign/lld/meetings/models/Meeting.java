package com.systemdesign.lld.meetings.models;

import java.time.Instant;
import java.util.Set;

public record Meeting(long id, String room, Set<String> attendees, Instant start, Instant end) {
    public Meeting {
        attendees = Set.copyOf(attendees);
        if (attendees.isEmpty() || !start.isBefore(end)) {
            throw new IllegalArgumentException("Invalid meeting");
        }
    }

    public boolean overlaps(Instant from, Instant until) {
        return start.isBefore(until) && from.isBefore(end);
    }
}
