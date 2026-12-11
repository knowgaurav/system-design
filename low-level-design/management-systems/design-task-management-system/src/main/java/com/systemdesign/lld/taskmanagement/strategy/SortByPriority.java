package com.systemdesign.lld.taskmanagement.strategy;

import com.systemdesign.lld.taskmanagement.entities.Task;
import com.systemdesign.lld.taskmanagement.enums.TaskPriority;

import java.util.Map;

public record SortByPriority(Map<Integer, TaskPriority> priorities) implements TaskSortStrategy {
    public SortByPriority {
        priorities = Map.copyOf(priorities);
    }

    public int compare(Task a, Task b) {
        return priorities
                .getOrDefault(b.id(), TaskPriority.NORMAL)
                .compareTo(priorities.getOrDefault(a.id(), TaskPriority.NORMAL));
    }
}
