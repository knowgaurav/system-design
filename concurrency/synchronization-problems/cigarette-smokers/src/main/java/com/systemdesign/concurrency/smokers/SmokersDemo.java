package com.systemdesign.concurrency.smokers;

import java.util.ArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.IntFunction;

public final class SmokersDemo {
    public static void main(String[] args) throws Exception {
        System.out.println(play(1));
    }

    static String play(int rounds) throws Exception {
        var table = new Smokers();
        var all = Smokers.Ingredient.values();
        var order = new StringBuffer();
        race(4, i -> () -> {
            for (int r = 0; r < rounds; r++) {
                if (i == 3) {
                    for (int j = 0; j < 3; j++) table.place(all[(j + 1) % 3], all[(j + 2) % 3]);
                } else {
                    table.take(all[i], () -> order.append(i));
                }
            }
        });
        return order.toString();
    }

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
}
