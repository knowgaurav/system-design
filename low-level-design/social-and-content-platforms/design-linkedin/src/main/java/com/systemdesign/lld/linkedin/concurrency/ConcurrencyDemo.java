package com.systemdesign.lld.linkedin.concurrency;

import com.systemdesign.lld.linkedin.services.NewsFeedService;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.IntConsumer;

public final class ConcurrencyDemo {
    public static void main(String[] args) {
        parallelLikes();
        System.out.println("Verified parallelLikes");
    }

    public static void parallelLikes() {
        var feed = new NewsFeedService();
        long post = feed.publish("A", "Hiring");
        race(32, i -> feed.like(post, "user" + i));
        check(
                feed.likes(post) == 32 && feed.search("hir").size() == 1,
                "feed.likes(post)==32&&feed.search(\"hir\").size()==1");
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
