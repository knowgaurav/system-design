package com.systemdesign.concurrency.unisexbathroom;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicIntegerArray;

import static com.systemdesign.concurrency.unisexbathroom.UnisexBathroomDemo.race;

public final class UnisexBathroomTest {

    private static void check(boolean ok) {
        if (!ok) throw new AssertionError("Invariant failed");
    }

    public static void main(String[] args) throws Exception {
        capacityAndExclusion();
        failedVisit();
        System.out.println("Passed 2 checks for UnisexBathroom");
    }

    private static void capacityAndExclusion() throws Exception {
        var room = new UnisexBathroom(3);
        var present = new AtomicIntegerArray(2);
        race(120, i -> () -> room.use(UnisexBathroom.Group.values()[i % 2], () -> {
            int group = i % 2;
            check(present.incrementAndGet(group) <= 3);
            check(present.get(1 - group) == 0);
            present.decrementAndGet(group);
        }));
        check(present.get(0) + present.get(1) == 0);
    }

    private static void failedVisit() throws Exception {
        var room = new UnisexBathroom(1);
        try {
            room.use(UnisexBathroom.Group.MEN, () -> { throw new IllegalStateException(); });
            throw new AssertionError();
        } catch (IllegalStateException expected) {
            var entered = new AtomicBoolean();
            race(1, i -> () -> room.use(UnisexBathroom.Group.WOMEN, () -> entered.set(true)));
            check(entered.get());
        }
    }
}
