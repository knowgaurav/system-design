package com.systemdesign.concurrency.ticketbookingsystem;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.IntFunction;

public final class TicketBookingSystemTest {

    @FunctionalInterface
    interface Job {
        void run() throws Exception;
    }

    static void race(int count, IntFunction<Job> jobs) throws Exception {
        var ready = new CountDownLatch(count);
        var start = new CountDownLatch(1);
        var pool = Executors.newVirtualThreadPerTaskExecutor();
        var results = new ArrayList<Future<Void>>();
        try {
            for (int i = 0; i < count; i++) {
                Job job = jobs.apply(i);
                results.add(pool.submit(() -> {
                    ready.countDown();
                    start.await();
                    job.run();
                    return null;
                }));
            }
            if (!ready.await(10, TimeUnit.SECONDS)) throw new TimeoutException("startup");
            start.countDown();
            for (var result : results) result.get(10, TimeUnit.SECONDS);
        } finally {
            pool.shutdownNow();
            if (!pool.awaitTermination(5, TimeUnit.SECONDS)) throw new TimeoutException("worker exit");
        }
    }

    private static void check(boolean ok) {
        if (!ok) throw new AssertionError("Invariant failed");
    }

    public static void main(String[] args) throws Exception {
        oneWinnerForOverlappingGroups();
        expiryAndOwnership();
        System.out.println("Passed 2 checks for TicketBookingSystem");
    }

    private static void oneWinnerForOverlappingGroups() throws Exception {
        var show = new TicketBookingSystem(Set.of("a", "b", "c"), () -> 0);
        var won = new AtomicInteger();
        race(40, i -> () -> {
            var seats = Set.of("b", i % 2 == 0 ? "a" : "c");
            if (show.holdSeats(seats, "u" + i, Duration.ofSeconds(1)).isPresent()) won.incrementAndGet();
        });
        check(won.get() == 1 && show.availableSeats().size() == 1);
    }

    private static void expiryAndOwnership() throws Exception {
        var now = new AtomicLong();
        var seats = Set.of("1");
        var show = new TicketBookingSystem(seats, now::get);
        long id = show.holdSeats(seats, "u", Duration.ofNanos(1)).orElseThrow().id();
        check(!show.confirmBooking(id, "v") && !show.releaseHold(id, "v"));
        now.incrementAndGet();
        check(!show.confirmBooking(id, "u"));
        long next = show.holdSeats(seats, "v", Duration.ofDays(1)).orElseThrow().id();
        check(!show.releaseHold(id, "u") && show.confirmBooking(next, "v"));
        check(show.booking(next).orElseThrow().seats().equals(seats) && show.availableSeats().isEmpty());
    }
}
