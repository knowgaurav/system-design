package com.systemdesign.lld.taskmanagement.entities;

import com.systemdesign.lld.taskmanagement.strategy.TaskSortStrategy;

import java.util.List;

public record TaskList(String name, List<Task> tasks) {
    public TaskList {
        tasks = List.copyOf(tasks);
    }

    public List<Task> sorted(TaskSortStrategy strategy) {
        return tasks.stream().sorted(strategy).toList();
    }
}
