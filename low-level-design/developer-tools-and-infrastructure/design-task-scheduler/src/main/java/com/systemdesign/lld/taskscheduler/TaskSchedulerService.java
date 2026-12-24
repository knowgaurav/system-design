package com.systemdesign.lld.taskscheduler;

import com.systemdesign.lld.taskscheduler.extensions.DurableQueue;
import com.systemdesign.lld.taskscheduler.observers.TaskExecutionObserver;
import com.systemdesign.lld.taskscheduler.strategies.SchedulingStrategy;
import com.systemdesign.lld.taskscheduler.tasks.Task;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/** A caller-driven scheduler. Deadlines are ordered by time, then submission order. */
public final class TaskSchedulerService {
    private record Job(long id, Instant due, Runnable action) {}

    private final PriorityQueue<Job> queue =
            new PriorityQueue<>(Comparator.comparing(Job::due).thenComparingLong(Job::id));
    private long sequence;

    public synchronized long schedule(Instant due, Runnable task) {
        queue.add(new Job(++sequence, Objects.requireNonNull(due), Objects.requireNonNull(task)));
        return sequence;
    }

    public synchronized boolean cancel(long id) {
        return queue.removeIf(job -> job.id() == id);
    }

    public synchronized Optional<Instant> next() {
        return Optional.ofNullable(queue.peek()).map(Job::due);
    }

    /**
     * Claim a batch under lock, then execute user code outside it. New jobs wait for the next poll.
     */
    public Map<Long, RuntimeException> runDue(Instant now) {
        var batch = new ArrayList<Job>();
        synchronized (this) {
            while (!queue.isEmpty() && !queue.element().due().isAfter(now)) {
                batch.add(queue.remove());
            }
        }
        Map<Long, RuntimeException> failures = new LinkedHashMap<>();
        for (var job : batch) {
            try {
                job.action().run();
            } catch (RuntimeException e) {
                failures.put(job.id(), e);
            }
        }
        return Map.copyOf(failures);
    }

    public synchronized int pending() {
        return queue.size();
    }

    public ScheduledExecutorService start(
            DurableQueue jobs, Clock clock, int workers, Duration interval) {
        if (workers < 1 || interval.toMillis() < 1) {
            throw new IllegalArgumentException();
        }
        var pool = Executors.newScheduledThreadPool(workers);
        for (int i = 0; i < workers; i++) {
            pool.scheduleWithFixedDelay(
                    () -> jobs.runOne(clock.instant()),
                    0,
                    interval.toMillis(),
                    TimeUnit.MILLISECONDS);
        }
        return pool;
    }

    private static final TaskSchedulerService INSTANCE = new TaskSchedulerService();

    public static TaskSchedulerService getInstance() {
        return INSTANCE;
    }

    private final DurableQueue jobs = new DurableQueue();
    private ScheduledExecutorService workers;
    private boolean closed;

    public void addObserver(TaskExecutionObserver observer) {
        jobs.observe(Objects.requireNonNull(observer));
    }

    public synchronized void initialize(int count) {
        if (closed || workers != null) {
            throw new IllegalStateException("Workers already started or stopped");
        }
        workers = start(jobs, Clock.systemUTC(), count, Duration.ofMillis(10));
    }

    public synchronized long submit(
            String name,
            Task task,
            Instant due,
            int priority,
            int retries,
            SchedulingStrategy recurrence) {
        if (closed) {
            throw new IllegalStateException("Stopped");
        }
        return jobs.submit(name, task, due, priority, retries, recurrence);
    }

    public synchronized void shutdown() {
        closed = true;
        jobs.shutdown();
        if (workers != null) {
            workers.shutdown();
        }
    }
}
