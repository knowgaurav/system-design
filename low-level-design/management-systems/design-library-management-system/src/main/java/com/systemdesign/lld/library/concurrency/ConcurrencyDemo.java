package com.systemdesign.lld.library.concurrency;

import com.systemdesign.lld.library.LibraryManagementSystem;
import com.systemdesign.lld.library.extensions.FinePolicy;

import java.time.LocalDate;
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
        limitedDownloads();
        System.out.println("Verified limitedDownloads");
    }

    public static void limitedDownloads() {
        var d = new LibraryManagementSystem(14, 5, FinePolicy.daily(25));
        d.license("T", 3);
        var n = new AtomicInteger();
        race(
                16,
                i -> {
                    try {
                        d.download("T", "m" + i, LocalDate.EPOCH);
                        n.incrementAndGet();
                    } catch (IllegalStateException full) {
                    }
                });
        check(n.get() == 3, "n.get()==3");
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
