package com.systemdesign.lld.taskmanagement;

import com.systemdesign.lld.taskmanagement.entities.ActivityLog;
import com.systemdesign.lld.taskmanagement.entities.Task;
import com.systemdesign.lld.taskmanagement.entities.User;
import com.systemdesign.lld.taskmanagement.enums.TaskStatus;
import com.systemdesign.lld.taskmanagement.extensions.Workflow;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Create and reassign tasks, advance them through the workflow and list pending work by owner. */
public final class TaskManagementSystem {
    private final Map<Integer, Task> tasks = new HashMap<>();
    private int sequence;

    public synchronized Task create(String title, String owner, LocalDate due) {
        if (title.isBlank() || owner.isBlank()) {
            throw new IllegalArgumentException("Missing details");
        }
        return save(
                new Task(++sequence, title, owner, Objects.requireNonNull(due), TaskStatus.TODO));
    }

    private Task save(Task task) {
        var old = tasks.put(task.id(), task);
        events.add(new ActivityLog(old, task, Instant.now()));
        return task;
    }

    private Task open(int id) {
        Task task = tasks.get(id);
        if (task == null) {
            throw new IllegalArgumentException("Unknown task");
        }
        if (task.status() == TaskStatus.DONE) {
            throw new IllegalStateException("Closed task");
        }
        return task;
    }

    public synchronized Task assign(int id, String owner) {
        if (owner.isBlank()) {
            throw new IllegalArgumentException("Missing owner");
        }
        Task task = open(id);
        return save(new Task(id, task.title(), owner, task.due(), task.status()));
    }

    public synchronized Task advance(int id) {
        Task task = open(id);
        return transition(id, Workflow.next(task.status()));
    }

    public synchronized Task transition(int id, TaskStatus next) {
        var task = open(id);
        if (!Workflow.state(task.status()).allows(Workflow.state(next))) {
            throw new IllegalStateException("Invalid transition");
        }
        return save(new Task(id, task.title(), task.owner(), task.due(), next));
    }

    public synchronized List<Task> pending(String owner) {
        return tasks.values().stream()
                .filter(t -> t.owner().equals(owner) && t.status() != TaskStatus.DONE)
                .sorted(Comparator.comparing(Task::due).thenComparingInt(Task::id))
                .toList();
    }

    private final List<ActivityLog> events = new ArrayList<>();

    public synchronized List<ActivityLog> history() {
        return List.copyOf(events);
    }

    public synchronized Task assign(int id, User user) {
        return assign(id, user.name());
    }
}
