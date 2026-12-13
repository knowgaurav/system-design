package com.systemdesign.lld.socialnetwork.concurrency;

import com.systemdesign.lld.socialnetwork.SocialNetworkFacade;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.IntConsumer;

public final class ConcurrencyDemo {
    public static void main(String[] args) {
        concurrentLikes();
        System.out.println("Verified concurrentLikes");
    }

    public static void concurrentLikes() {
        var s = new SocialNetworkFacade();
        long p = s.page("A", "Hello");
        race(
                30,
                i -> {
                    s.like("u" + i, p);
                    s.like("u" + i, p);
                    s.feed("A", 1);
                });
        check(s.feed("A", 1).getFirst().likes() == 30, "s.feed(\"A\",1).getFirst().likes()==30");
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
