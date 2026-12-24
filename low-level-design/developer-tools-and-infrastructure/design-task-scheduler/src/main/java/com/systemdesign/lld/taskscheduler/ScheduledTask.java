package com.systemdesign.lld.taskscheduler;

import com.systemdesign.lld.taskscheduler.strategies.SchedulingStrategy;

import java.time.Instant;
import java.util.Objects;

public record ScheduledTask(
        long id,
        String key,
        Instant due,
        int priority,
        int retries,
        int attempt,
        SchedulingStrategy schedule)
        implements Comparable<ScheduledTask> {
    public ScheduledTask {
        Objects.requireNonNull(due);
        Objects.requireNonNull(schedule);
    }

    public int compareTo(ScheduledTask other) {
        int cmp = due.compareTo(other.due);
        return cmp != 0 ? cmp : Long.compare(id, other.id);
    }

    public ScheduledTask at(Instant next, int count) {
        return new ScheduledTask(id, key, next, priority, retries, count, schedule);
    }
}
