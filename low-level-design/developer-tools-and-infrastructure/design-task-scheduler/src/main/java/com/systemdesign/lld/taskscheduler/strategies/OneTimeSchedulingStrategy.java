package com.systemdesign.lld.taskscheduler.strategies;

import java.time.Instant;
import java.util.Optional;

public final class OneTimeSchedulingStrategy implements SchedulingStrategy {
    public Optional<Instant> next(Instant last) {
        return Optional.empty();
    }

    public String encoded() {
        return "once";
    }
}
