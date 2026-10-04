package com.systemdesign.concurrency.fizzbuzz;

import java.util.ArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.IntFunction;

public final class FizzBuzzDemo {
    public static void main(String[] args) throws Exception {
        System.out.println(render(16).strip());
    }

    static String render(int n) throws Exception {
        var out = new StringBuffer();
        var printer = new FizzBuzz(n);
        Job[] roles = {
            () -> printer.fizz(() -> out.append("fizz ")),
            () -> printer.buzz(() -> out.append("buzz ")),
            () -> printer.fizzbuzz(() -> out.append("fizzbuzz ")),
            () -> printer.number(x -> out.append(x).append(" "))
        };
        race(roles.length, i -> roles[i]);
        return out.toString();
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
