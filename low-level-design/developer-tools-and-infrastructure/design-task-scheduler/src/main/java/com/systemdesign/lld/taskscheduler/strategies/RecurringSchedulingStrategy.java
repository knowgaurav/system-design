package com.systemdesign.lld.taskscheduler.strategies;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

public record RecurringSchedulingStrategy(Duration interval) implements SchedulingStrategy {
    public RecurringSchedulingStrategy {
        if (!interval.isPositive()) {
            throw new IllegalArgumentException();
        }
    }

    public Optional<Instant> next(Instant last) {
        return Optional.of(last.plus(interval));
    }

    public String encoded() {
        return interval.toString();
    }
}
