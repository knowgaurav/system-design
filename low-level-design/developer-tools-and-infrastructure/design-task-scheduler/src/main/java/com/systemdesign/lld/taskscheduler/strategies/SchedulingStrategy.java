package com.systemdesign.lld.taskscheduler.strategies;

import com.systemdesign.lld.taskscheduler.extensions.Cron;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

public interface SchedulingStrategy {
    Optional<Instant> next(Instant last);

    String encoded();

    static SchedulingStrategy decode(String text) {
        if (text.startsWith("cron ")) {
            return new Cron(text.substring(5));
        }
        return text.equals("once")
                ? new OneTimeSchedulingStrategy()
                : new RecurringSchedulingStrategy(Duration.parse(text));
    }
}
