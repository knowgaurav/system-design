package com.systemdesign.lld.taskscheduler;

import com.systemdesign.lld.taskscheduler.extensions.Cron;
import com.systemdesign.lld.taskscheduler.extensions.DurableQueue;
import com.systemdesign.lld.taskscheduler.observers.LoggingObserver;
import com.systemdesign.lld.taskscheduler.strategies.OneTimeSchedulingStrategy;
import com.systemdesign.lld.taskscheduler.tasks.PrintMessageTask;

import java.time.Instant;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public final class TaskSchedulerDemo {
    public static void main(String[] args) throws Exception {
        var queue = new DurableQueue();
        queue.observe(new LoggingObserver());
        queue.bind("report", new PrintMessageTask("Generating report"));
        queue.add("report", Instant.EPOCH, 5, 2, new Cron("0 8 * * 1"));
        queue.runOne(Instant.EPOCH);
        System.out.println("Scheduled again = " + queue.size());
        System.out.println(new Cron("0 8 * * 1").next(Instant.EPOCH));

        var scheduler = TaskSchedulerService.getInstance();
        var finished = new CountDownLatch(3);
        scheduler.addObserver(new LoggingObserver());
        scheduler.addObserver((job, status) -> finished.countDown());
        var once = new OneTimeSchedulingStrategy();
        var due = Instant.EPOCH;
        scheduler.submit("archive", new PrintMessageTask("Archiving reports"), due, 1, 0, once);
        scheduler.submit("alert", new PrintMessageTask("Sending urgent alert"), due, 5, 0, once);
        scheduler.submit("summary", new PrintMessageTask("Sending summary"), due, 1, 0, once);
        scheduler.initialize(1);
        try {
            if (!finished.await(5, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Worker timeout");
            }
        } finally {
            scheduler.shutdown();
        }
    }
}
