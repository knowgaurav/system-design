package com.systemdesign.concurrency.taskscheduler;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;

public final class TaskScheduler implements AutoCloseable {
    private final Map<String, CompletableFuture<Void>> tasks = new HashMap<>();
    private final ExecutorService pool;
    private boolean closed;

    public TaskScheduler(int workers) {
        pool = Executors.newFixedThreadPool(workers);
    }

    public synchronized CompletionStage<Void> submit(String id, List<String> dependencies, Runnable action) {
        if (closed) throw new RejectedExecutionException();
        if (tasks.containsKey(id)) throw new IllegalArgumentException("duplicate task");
        var parents = dependencies.stream().map(this::lookup).toArray(CompletableFuture<?>[]::new);
        var task = CompletableFuture.allOf(parents).thenRunAsync(action, pool);
        tasks.put(id, task);
        return task.minimalCompletionStage();
    }

    public synchronized Future.State state(String id) {
        return lookup(id).state();
    }

    private CompletableFuture<Void> lookup(String id) {
        var task = tasks.get(id);
        if (task == null) throw new IllegalArgumentException("unknown dependency " + id);
        return task;
    }

    public synchronized CompletionStage<Void> completion() {
        return CompletableFuture.allOf(tasks.values().toArray(CompletableFuture<?>[]::new))
                .minimalCompletionStage();
    }

    @Override
    public void close() {
        synchronized (this) {
            closed = true;
        }
        completion().handle((result, failure) -> null).toCompletableFuture().join();
        pool.close();
    }
}
