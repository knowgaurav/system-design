package com.systemdesign.concurrency.taskscheduler;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public final class TaskSchedulerDemo {
    public static void main(String[] args) throws Exception {
        try (var scheduler = new TaskScheduler(2)) {
            var total = new AtomicInteger();
            scheduler.submit("left", List.of(), () -> total.addAndGet(2));
            scheduler.submit("right", List.of(), () -> total.addAndGet(3));
            scheduler.submit("sum", List.of("left", "right"), () -> System.out.println("Sum = " + total.get()));
            scheduler.completion().toCompletableFuture().get();
        }
    }
}
