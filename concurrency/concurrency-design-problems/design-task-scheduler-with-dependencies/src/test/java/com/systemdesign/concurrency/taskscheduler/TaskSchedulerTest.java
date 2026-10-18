package com.systemdesign.concurrency.taskscheduler;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public final class TaskSchedulerTest {

    private static void check(boolean ok) {
        if (!ok) throw new AssertionError("Invariant failed");
    }

    public static void main(String[] args) throws Exception {
        joinOnce();
        transitiveFailure();
        System.out.println("Passed 2 checks for TaskScheduler");
    }

    private static void joinOnce() throws Exception {
        try (var s = new TaskScheduler(2)) {
            var ready = new CountDownLatch(2);
            var count = new AtomicInteger();
            Runnable parent = () -> {
                ready.countDown();
                try {
                    check(ready.await(5, TimeUnit.SECONDS));
                    count.incrementAndGet();
                } catch (InterruptedException e) {
                    throw new AssertionError(e);
                }
            };
            s.submit("a", List.of(), parent);
            s.submit("b", List.of(), parent);
            s.submit("c", List.of("a", "b"), () -> check(count.getAndIncrement() == 2));
            s.completion().toCompletableFuture().get();
            check(count.get() == 3);
        }
    }

    private static void transitiveFailure() throws Exception {
        try (var s = new TaskScheduler(1)) {
            var calls = new AtomicInteger();
            s.submit("a", List.of(), () -> { throw new IllegalStateException(); });
            s.submit("b", List.of("a"), calls::incrementAndGet);
            s.submit("c", List.of("b"), calls::incrementAndGet);
            s.submit("d", List.of(), calls::incrementAndGet);
            try {
                s.completion().toCompletableFuture().get();
                throw new AssertionError();
            } catch (ExecutionException expected) {
                check(calls.get() == 1 && s.state("c") == Future.State.FAILED);
                check(s.state("d") == Future.State.SUCCESS);
            }
        }
    }
}
