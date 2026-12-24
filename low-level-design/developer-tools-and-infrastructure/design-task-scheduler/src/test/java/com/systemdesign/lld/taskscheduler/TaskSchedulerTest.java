package com.systemdesign.lld.taskscheduler;

import com.systemdesign.lld.taskscheduler.concurrency.ConcurrencyDemo;
import com.systemdesign.lld.taskscheduler.enums.TaskStatus;
import com.systemdesign.lld.taskscheduler.extensions.Cron;
import com.systemdesign.lld.taskscheduler.extensions.DurableQueue;
import com.systemdesign.lld.taskscheduler.strategies.OneTimeSchedulingStrategy;
import com.systemdesign.lld.taskscheduler.tasks.DataBackupTask;
import com.systemdesign.lld.taskscheduler.tasks.PrintMessageTask;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public final class TaskSchedulerTest {
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        run("deadlineOrder", TaskSchedulerTest::deadlineOrder);
        run("batchIsolation", TaskSchedulerTest::batchIsolation);
        run("cancelOnce", TaskSchedulerTest::cancelOnce);
        run("retryPriorityAndShutdown", TaskSchedulerTest::retryPriorityAndShutdown);
        run("recoverAndResume", TaskSchedulerTest::recoverAndResume);
        run("singleClaim", ConcurrencyDemo::singleClaim);
        run("backupContents", TaskSchedulerTest::backupContents);
        run("serviceWorkerLifecycle", TaskSchedulerTest::serviceWorkerLifecycle);
        System.out.printf("Results: %d passed, %d failed%n", passed, failed);
        if (failed != 0) {
            throw new AssertionError(failed + " test(s) failed");
        }
    }

    private static void run(String name, Runnable test) {
        try {
            test.run();
            passed++;
            System.out.println("  [PASS] " + name);
        } catch (AssertionError | RuntimeException failure) {
            failed++;
            System.err.println("  [FAIL] " + name);
            failure.printStackTrace();
        }
    }

    private static void deadlineOrder() {
        var scheduler = new TaskSchedulerService();
        var log = new ArrayList<Integer>();
        var now = Instant.EPOCH;
        long later = scheduler.schedule(now.plusSeconds(1), () -> log.add(3));
        scheduler.schedule(now, () -> log.add(1));
        scheduler.schedule(now, () -> log.add(2));
        scheduler.runDue(now);
        if (!(log.equals(List.of(1, 2)))) {
            throw new AssertionError("log.equals(List.of(1,2))");
        }
        if (!(scheduler.cancel(later) && scheduler.next().isEmpty())) {
            throw new AssertionError("scheduler.cancel(later)&&scheduler.next().isEmpty()");
        }
    }

    private static void batchIsolation() {
        var scheduler = new TaskSchedulerService();
        var calls = new AtomicInteger();
        long bad =
                scheduler.schedule(
                        Instant.EPOCH,
                        () -> {
                            throw new IllegalArgumentException();
                        });
        scheduler.schedule(
                Instant.EPOCH, () -> scheduler.schedule(Instant.EPOCH, calls::incrementAndGet));
        if (!(scheduler.runDue(Instant.EPOCH).containsKey(bad) && calls.get() == 0)) {
            throw new AssertionError(
                    "scheduler.runDue(Instant.EPOCH).containsKey(bad)&&calls.get()==0");
        }
        scheduler.runDue(Instant.EPOCH);
        if (!(calls.get() == 1)) {
            throw new AssertionError("calls.get()==1");
        }
    }

    private static void cancelOnce() {
        var scheduler = new TaskSchedulerService();
        long id =
                scheduler.schedule(
                        Instant.EPOCH,
                        () -> {
                            throw new AssertionError();
                        });
        if (!(scheduler.cancel(id) && !scheduler.cancel(id))) {
            throw new AssertionError("scheduler.cancel(id)&&!scheduler.cancel(id)");
        }
        if (!(scheduler.runDue(Instant.MAX).isEmpty())) {
            throw new AssertionError("scheduler.runDue(Instant.MAX).isEmpty()");
        }
    }

    private static void assertThrows(Class<? extends RuntimeException> type, Runnable action) {
        try {
            action.run();
        } catch (RuntimeException e) {
            if (type.isInstance(e)) {
                return;
            }
            throw e;
        }
        throw new AssertionError(type.getName());
    }

    private static void retryPriorityAndShutdown() {
        var q = new DurableQueue();
        var calls = new AtomicInteger();
        var order = new ArrayList<String>();
        q.bind("a", () -> order.add("a"));
        q.bind(
                "b",
                () -> {
                    if (calls.incrementAndGet() == 1) {
                        throw new IllegalArgumentException();
                    }
                    order.add("b");
                });
        var once = new OneTimeSchedulingStrategy();
        q.add("a", Instant.EPOCH, 0, 0, once);
        q.add("b", Instant.EPOCH, 5, 1, once);
        q.runOne(Instant.EPOCH);
        check(calls.get() == 1 && order.isEmpty(), "calls.get()==1&&order.isEmpty()");
        q.runOne(Instant.EPOCH);
        q.runOne(Instant.EPOCH.plusSeconds(1));
        check(order.equals(List.of("a", "b")), "order.equals(List.of(\"a\",\"b\"))");
        q.shutdown();
        assertThrows(IllegalStateException.class, () -> q.add("a", Instant.EPOCH, 0, 0, once));
    }

    private static void recoverAndResume() {
        try {
            var path = Files.createTempFile("schedule", ".dat");
            try {
                var q = new DurableQueue();
                q.bind("tick", () -> {});
                q.add("tick", Instant.EPOCH, 1, 0, new Cron("*/5 * * * *"));
                q.save(path);
                var copy = DurableQueue.restore(path);
                var n = new AtomicInteger();
                copy.bind("tick", n::incrementAndGet);
                copy.runOne(Instant.EPOCH);
                check(
                        !copy.runOne(Instant.EPOCH.plusSeconds(299))
                                && copy.runOne(Instant.EPOCH.plusSeconds(300))
                                && n.get() == 2,
                        "!copy.runOne(Instant.EPOCH.plusSeconds(299))&&copy.runOne(Instant.EPOCH.plusSeconds(300))&&n.get()==2");
            } finally {
                Files.deleteIfExists(path);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void backupContents() {
        try {
            var directory = Files.createTempDirectory("scheduler-test");
            var from = directory.resolve("input");
            var to = directory.resolve("output");
            try {
                Files.writeString(from, "ready");
                new DataBackupTask(from, to).run();
                check(Files.mismatch(from, to) == -1, "Files.mismatch(from,to)==-1");
            } finally {
                Files.deleteIfExists(to);
                Files.deleteIfExists(from);
                Files.deleteIfExists(directory);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void serviceWorkerLifecycle() {
        var scheduler = new TaskSchedulerService();
        var done = new CountDownLatch(2);
        var completed = new ArrayList<String>();
        scheduler.addObserver(
                (job, status) -> {
                    if (status == TaskStatus.COMPLETED) {
                        completed.add(job.key());
                        done.countDown();
                    }
                });
        var once = new OneTimeSchedulingStrategy();
        var task = new PrintMessageTask("worker");
        scheduler.submit("normal", task, Instant.EPOCH, 1, 0, once);
        scheduler.submit("urgent", task, Instant.EPOCH, 5, 0, once);
        scheduler.initialize(1);
        try {
            check(done.await(5, TimeUnit.SECONDS), "done.await(5,TimeUnit.SECONDS)");
            check(
                    completed.equals(List.of("urgent", "normal")),
                    "completed.equals(List.of(\"urgent\",\"normal\"))");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError(e);
        } finally {
            scheduler.shutdown();
        }
        assertThrows(IllegalStateException.class, () -> scheduler.initialize(1));
    }
}
