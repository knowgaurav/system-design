package com.systemdesign.lld.moviebooking.concurrency;

import com.systemdesign.lld.moviebooking.BookingManager;
import com.systemdesign.lld.moviebooking.models.Screen;
import com.systemdesign.lld.moviebooking.models.Show;
import com.systemdesign.lld.moviebooking.strategies.pricing.WeekdayPricingStrategy;

import java.time.Duration;
import java.time.Instant;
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
        sameSeat();
        System.out.println("Verified sameSeat");
    }

    public static void sameSeat() {
        var m =
                new BookingManager(
                        new Show(new Screen(List.of("R"), 1), Instant.EPOCH.plusSeconds(7200), 100),
                        Duration.ofMinutes(5),
                        new WeekdayPricingStrategy());
        var n = new AtomicInteger();
        race(
                16,
                i -> {
                    if (m.reserve("u" + i, 1, Instant.EPOCH).isPresent()) {
                        n.incrementAndGet();
                    }
                });
        check(n.get() == 1, "n.get()==1");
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
