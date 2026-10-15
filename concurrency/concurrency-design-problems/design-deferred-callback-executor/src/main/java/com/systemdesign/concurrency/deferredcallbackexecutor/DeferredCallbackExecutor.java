package com.systemdesign.concurrency.deferredcallbackexecutor;

import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public final class DeferredCallbackExecutor implements AutoCloseable {
    private final ScheduledThreadPoolExecutor timer = new ScheduledThreadPoolExecutor(1);

    public DeferredCallbackExecutor() {
        timer.setRemoveOnCancelPolicy(true);
        timer.setExecuteExistingDelayedTasksAfterShutdownPolicy(false);
    }

    public Ticket schedule(Runnable action, long delayMs) {
        if (delayMs < 0) throw new IllegalArgumentException();
        var ticket = new Ticket();
        Objects.requireNonNull(action);
        ticket.future = timer.schedule(() -> {
            if (ticket.claimed.compareAndSet(false, true)) action.run();
        }, delayMs, TimeUnit.MILLISECONDS);
        return ticket;
    }

    public static final class Ticket {
        private final AtomicBoolean claimed = new AtomicBoolean();
        private ScheduledFuture<?> future;

        public boolean cancel() {
            return claimed.compareAndSet(false, true) && future.cancel(false);
        }

        public void await() throws InterruptedException, ExecutionException {
            future.get();
        }
    }

    @Override
    public void close() {
        timer.close();
    }
}
