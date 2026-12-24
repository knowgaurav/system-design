package com.systemdesign.lld.taskscheduler.extensions;

import com.systemdesign.lld.taskscheduler.ScheduledTask;
import com.systemdesign.lld.taskscheduler.enums.TaskStatus;
import com.systemdesign.lld.taskscheduler.exceptions.TaskSchedulerException;
import com.systemdesign.lld.taskscheduler.observers.TaskExecutionObserver;
import com.systemdesign.lld.taskscheduler.strategies.SchedulingStrategy;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Stream;

public final class DurableQueue {
    private final Map<String, Runnable> actions = new ConcurrentHashMap<>();
    private final PriorityQueue<ScheduledTask> queue = new PriorityQueue<>();
    private final Map<Long, ScheduledTask> running = new HashMap<>();
    private final List<TaskExecutionObserver> listeners = new CopyOnWriteArrayList<>();
    private long sequence;
    private boolean stopped;

    public void bind(String key, Runnable action) {
        actions.put(key, action);
    }

    public void observe(TaskExecutionObserver listener) {
        listeners.add(listener);
    }

    public synchronized long add(
            String key, Instant due, int priority, int retries, SchedulingStrategy schedule) {
        if (stopped) {
            throw new IllegalStateException("Closed");
        }
        if (!actions.containsKey(key) || retries < 0) {
            throw new IllegalArgumentException("Unknown job or invalid retries");
        }
        var job = new ScheduledTask(++sequence, key, due, priority, retries, 0, schedule);
        queue.add(job);
        return sequence;
    }

    public synchronized boolean cancel(long id) {
        return queue.removeIf(j -> j.id() == id);
    }

    public synchronized void shutdown() {
        stopped = true;
    }

    public synchronized int size() {
        return queue.size();
    }

    public synchronized boolean shouldYield(int priority, Instant now) {
        return queue.stream().anyMatch(t -> !t.due().isAfter(now) && t.priority() > priority);
    }

    public static final class Yield extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }

    public boolean runOne(Instant now) {
        ScheduledTask job;
        synchronized (this) {
            if (stopped) {
                return false;
            }
            job =
                    queue.stream()
                            .filter(t -> !t.due().isAfter(now))
                            .min(
                                    Comparator.comparingInt(ScheduledTask::priority)
                                            .reversed()
                                            .thenComparing(Comparator.naturalOrder()))
                            .orElse(null);
            if (job == null) {
                return false;
            }
            if (!actions.containsKey(job.key())) {
                throw new TaskSchedulerException("Bind " + job.key());
            }
            queue.remove(job);
            running.put(job.id(), job);
        }
        TaskStatus result;
        ScheduledTask next = null;
        try {
            actions.get(job.key()).run();
            result = TaskStatus.COMPLETED;
            var due = job.schedule().next(job.due());
            if (due.isPresent()) {
                next = job.at(due.get(), 0);
            }
        } catch (Yield pause) {
            next = job;
            result = TaskStatus.PENDING;
        } catch (RuntimeException failure) {
            result = TaskStatus.FAILED;
            if (job.attempt() < job.retries()) {
                next =
                        job.at(
                                now.plusSeconds(1L << Math.min(20, job.attempt())),
                                job.attempt() + 1);
                result = TaskStatus.RETRYING;
            }
        } finally {
            synchronized (this) {
                running.remove(job.id());
                if (next != null) {
                    queue.add(next);
                }
            }
        }
        for (var observer : listeners) {
            observer.onEvent(job, result);
        }
        return true;
    }

    public synchronized void save(Path path) throws IOException {
        var temp = Files.createTempFile(path.toAbsolutePath().getParent(), "jobs", ".tmp");
        try {
            try (var out = new DataOutputStream(Files.newOutputStream(temp))) {
                out.writeLong(sequence);
                out.writeInt(queue.size() + running.size());
                for (var job : Stream.concat(queue.stream(), running.values().stream()).toList()) {
                    out.writeLong(job.id());
                    out.writeUTF(job.key());
                    out.writeUTF(job.due().toString());
                    out.writeInt(job.priority());
                    out.writeInt(job.retries());
                    out.writeInt(job.attempt());
                    out.writeUTF(job.schedule().encoded());
                }
            }
            Files.move(
                    temp,
                    path,
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    public static DurableQueue restore(Path path) throws IOException {
        var restored = new DurableQueue();
        try (var in = new DataInputStream(Files.newInputStream(path))) {
            restored.sequence = in.readLong();
            for (int n = in.readInt(); n > 0; n--) {
                restored.queue.add(
                        new ScheduledTask(
                                in.readLong(),
                                in.readUTF(),
                                Instant.parse(in.readUTF()),
                                in.readInt(),
                                in.readInt(),
                                in.readInt(),
                                SchedulingStrategy.decode(in.readUTF())));
            }
        }
        return restored;
    }

    public synchronized long submit(
            String key,
            Runnable task,
            Instant due,
            int priority,
            int retries,
            SchedulingStrategy recurrence) {
        if (actions.putIfAbsent(key, task) != null) {
            throw new IllegalArgumentException("Duplicate task key");
        }
        try {
            return add(key, due, priority, retries, recurrence);
        } catch (RuntimeException error) {
            actions.remove(key, task);
            throw error;
        }
    }
}
