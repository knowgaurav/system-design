package com.systemdesign.concurrency.readerswriters;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static com.systemdesign.concurrency.readerswriters.ReadersWritersDemo.race;

public final class ReadersWritersTest {

    private static void check(boolean ok) {
        if (!ok) throw new AssertionError("Invariant failed");
    }

    public static void main(String[] args) throws Exception {
        parallelReaders();
        exclusiveUpdates();
        System.out.println("Passed 2 checks for ReadersWriters");
    }

    private static void parallelReaders() throws Exception {
        var gate = new ReadersWriters();
        var together = new CountDownLatch(2);
        race(2, i -> () -> gate.read(() -> {
            together.countDown();
            try {
                check(together.await(5, TimeUnit.SECONDS));
            } catch (InterruptedException e) {
                throw new AssertionError(e);
            }
        }));
    }

    private static void exclusiveUpdates() throws Exception {
        var gate = new ReadersWriters();
        int[] pair = {0, 0};
        race(200, i -> () -> {
            if (i % 2 == 0) gate.write(() -> {
                pair[0]++;
                pair[1]++;
            });
            else gate.read(() -> check(pair[0] == pair[1]));
        });
        check(pair[0] == 100 && pair[1] == 100);
    }
}
