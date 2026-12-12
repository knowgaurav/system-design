package com.systemdesign.lld.inventory.concurrency;

import com.systemdesign.lld.inventory.InventoryManagementSystem;
import com.systemdesign.lld.inventory.extensions.Sourcing;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.IntConsumer;

public final class ConcurrencyDemo {
    public static void main(String[] args) {
        competingTransfers();
        System.out.println("Verified competingTransfers");
    }

    public static void competingTransfers() {
        var net = new InventoryManagementSystem(5, 20, Sourcing.MOST_STOCK);
        net.receive("A", "p", 16);
        race(16, i -> net.transfer("B" + i, "p", 1));
        check(
                net.count("A", "p") == 0 && net.reorders().size() == 1,
                "net.count(\"A\",\"p\")==0&&net.reorders().size()==1");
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
