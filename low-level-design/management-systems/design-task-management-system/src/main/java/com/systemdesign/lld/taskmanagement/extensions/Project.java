package com.systemdesign.lld.taskmanagement.extensions;

import com.systemdesign.lld.taskmanagement.TaskManagementSystem;
import com.systemdesign.lld.taskmanagement.entities.Comment;
import com.systemdesign.lld.taskmanagement.entities.Task;
import com.systemdesign.lld.taskmanagement.enums.TaskStatus;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.Predicate;

public final class Project {
    private final TaskManagementSystem tasks = new TaskManagementSystem();
    private final Map<Integer, Task> all = new TreeMap<>();
    private final Map<Integer, Set<Integer>> needs = new HashMap<>();
    private final Map<Integer, Set<String>> tags = new HashMap<>();
    private final Map<String, Predicate<Task>> filters = new HashMap<>();
    private final Map<Integer, Integer> ranks = new HashMap<>();
    private final List<Consumer<Task>> listeners = new CopyOnWriteArrayList<>();
    private final Set<Integer> reminded = new HashSet<>();
    private final TaskOrder order;
    private final int days;

    public Project(TaskOrder order, int days) {
        if (days < 0) {
            throw new IllegalArgumentException();
        }
        this.order = order;
        this.days = days;
    }

    public void observe(Consumer<Task> callback) {
        listeners.add(callback);
    }

    public synchronized Task add(
            String title, String owner, LocalDate due, int priority, Set<String> labels) {
        var copy = Set.copyOf(labels);
        Task t = tasks.create(title, owner, due);
        all.put(t.id(), t);
        tags.put(t.id(), copy);
        ranks.put(t.id(), priority);
        needs.put(t.id(), new HashSet<>());
        return t;
    }

    private boolean reachable(int start, int target, Set<Integer> seen) {
        if (start == target) {
            return true;
        }
        return seen.add(start)
                && needs.get(start).stream().anyMatch(n -> reachable(n, target, seen));
    }

    public synchronized void requires(int parent, int child) {
        if (!all.containsKey(parent)
                || !all.containsKey(child)
                || all.get(parent).status() == TaskStatus.DONE
                || reachable(child, parent, new HashSet<>())) {
            throw new IllegalArgumentException("Invalid dependency");
        }
        needs.get(parent).add(child);
    }

    public Task advance(int id) {
        Task task;
        synchronized (this) {
            if (!all.containsKey(id)) {
                throw new IllegalArgumentException();
            }
            if (all.get(id).status() == TaskStatus.IN_PROGRESS
                    && needs.get(id).stream()
                            .anyMatch(n -> all.get(n).status() != TaskStatus.DONE)) {
                throw new IllegalStateException("Open dependencies");
            }
            task = tasks.advance(id);
            all.put(id, task);
        }
        listeners.forEach(c -> c.accept(task));
        return task;
    }

    public Task assign(int id, String owner) {
        Task updated;
        synchronized (this) {
            updated = tasks.assign(id, owner);
            all.put(id, updated);
            reminded.remove(id);
        }
        listeners.forEach(c -> c.accept(updated));
        return updated;
    }

    public synchronized void save(String name, String tag) {
        filters.put(name, t -> tags.get(t.id()).contains(tag));
    }

    public synchronized List<Task> view(String name) {
        return all.values().stream().filter(filters.get(name)).sorted(order.sort(ranks)).toList();
    }

    public synchronized List<Task> reminders(LocalDate now) {
        return all.values().stream()
                .filter(
                        t ->
                                t.status() != TaskStatus.DONE
                                        && !t.due().isAfter(now.plusDays(days))
                                        && !reminded.contains(t.id()))
                .sorted(order.sort(ranks))
                .peek(t -> reminded.add(t.id()))
                .toList();
    }

    private final Map<Integer, List<Comment>> notes = new HashMap<>();

    public synchronized void comment(int id, Comment note) {
        if (!all.containsKey(id)) {
            throw new IllegalArgumentException();
        }
        notes.computeIfAbsent(id, k -> new ArrayList<>()).add(note);
    }

    public synchronized List<Comment> comments(int id) {
        return List.copyOf(notes.getOrDefault(id, List.of()));
    }
}
