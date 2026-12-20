package com.systemdesign.lld.meetings.models;

import java.time.Instant;

public record TimeSlot(Instant from, Instant until) {
    public TimeSlot {
        if (!from.isBefore(until)) {
            throw new IllegalArgumentException();
        }
    }
}
