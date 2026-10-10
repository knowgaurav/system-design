package com.systemdesign.concurrency.diningphilosophers;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicIntegerArray;

import static com.systemdesign.concurrency.diningphilosophers.DiningPhilosophersDemo.race;

public final class DiningPhilosophersTest {

    private static void check(boolean ok) {
        if (!ok) throw new AssertionError("Invariant failed");
    }

    public static void main(String[] args) throws Exception {
        neighborsNeverOverlap();
        failedMealReleasesBoth();
        System.out.println("Passed 2 checks for DiningPhilosophers");
    }

    private static void neighborsNeverOverlap() throws Exception {
        var table = new DiningPhilosophers(5);
        var busy = new AtomicIntegerArray(5);
        var count = new AtomicInteger();
        race(5, i -> () -> {
            for (int n = 0; n < 100; n++) table.eat(i, () -> {
                check(busy.incrementAndGet(i) == 1);
                check(busy.incrementAndGet((i + 1) % 5) == 1);
                count.incrementAndGet();
                busy.decrementAndGet(i);
                busy.decrementAndGet((i + 1) % 5);
            });
        });
        check(count.get() == 500);
    }

    private static void failedMealReleasesBoth() throws Exception {
        var table = new DiningPhilosophers(2);
        try {
            table.eat(1, () -> { throw new IllegalStateException(); });
            throw new AssertionError();
        } catch (IllegalStateException expected) {
            var ate = new AtomicBoolean();
            race(1, i -> () -> table.eat(0, () -> ate.set(true)));
            check(ate.get());
        }
    }
}
