package com.systemdesign.lld.chat.concurrency;

import com.systemdesign.lld.chat.OneToOneChat;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.IntConsumer;

public final class ConcurrencyDemo {
    public static void main(String[] args) {
        messageSequence();
        System.out.println("Verified messageSequence");
    }

    public static void messageSequence() {
        var c = new OneToOneChat("A", "B");
        race(40, i -> c.send("A", "text" + i));
        check(
                c.history("B", 30, 10).getLast().sequence() == 40
                        && c.readNew("B").size() == 40
                        && c.receipts("A", 1).equals(List.of("B")),
                "c.history(\"B\",30,10).getLast().sequence()==40&&c.readNew(\"B\").size()==40&&c.receipts(\"A\",1).equals(List.of(\"B\"))");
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
