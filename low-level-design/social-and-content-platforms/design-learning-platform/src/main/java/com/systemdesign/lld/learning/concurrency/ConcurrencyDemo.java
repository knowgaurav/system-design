package com.systemdesign.lld.learning.concurrency;

import com.systemdesign.lld.learning.LearningPlatformFacade;
import com.systemdesign.lld.learning.composite.Course;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntConsumer;

public final class ConcurrencyDemo {
    public static void main(String[] args) {
        oneCertificate();
        System.out.println("Verified oneCertificate");
    }

    public static void oneCertificate() {
        var s = new LearningPlatformFacade();
        s.publish(new Course("X", List.of("A")));
        s.enroll("P", "X");
        var calls = new AtomicInteger();
        s.observe((p, c) -> calls.incrementAndGet());
        race(20, i -> s.complete("P", "X", "A"));
        check(calls.get() == 1, "calls.get()==1");
    }

    private static void race(int workers, IntConsumer action) {
        var start = new CountDownLatch(1);
        try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<Void>> jobs = new ArrayList<>();
            for (int i = 0; i < workers; i++) {
                int id = i;
                jobs.add(
                        pool.submit(
                                () -> {
                                    start.await();
                                    action.accept(id);
                                    return null;
                                }));
            }
            start.countDown();
            for (var job : jobs) {
                job.get(10, TimeUnit.SECONDS);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError(e);
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
