package com.systemdesign.lld.taskmanagement.extensions;

import com.systemdesign.lld.taskmanagement.entities.Task;

import java.util.Comparator;
import java.util.Map;

public enum TaskOrder {
    DEADLINE,
    PRIORITY;

    public Comparator<Task> sort(Map<Integer, Integer> ranks) {
        Comparator<Task> dates = Comparator.comparing(Task::due).thenComparingInt(Task::id);
        return this == DEADLINE
                ? dates
                : Comparator.<Task>comparingInt(t -> ranks.get(t.id()))
                        .reversed()
                        .thenComparing(dates);
    }
}
