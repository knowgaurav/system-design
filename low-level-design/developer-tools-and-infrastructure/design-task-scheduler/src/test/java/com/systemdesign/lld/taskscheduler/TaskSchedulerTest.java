package com.systemdesign.lld.taskscheduler;

import java.time.*;

public class TaskSchedulerTest {
    public static void main(String[] args) throws Exception {
        if (!TaskSchedulerTest.class.desiredAssertionStatus()) throw new IllegalStateException("Run with -ea");
        var time = LocalDateTime.of(2030, 1, 1, 9, 0);
        var once = new OneTimeSchedulingStrategy(time);
        assert once.getNextExecutionTime(null).orElseThrow().equals(time);
        assert once.getNextExecutionTime(time).isEmpty();
        var recurring = new RecurringSchedulingStrategy(Duration.ofSeconds(5));
        assert recurring.getNextExecutionTime(time).orElseThrow().equals(time.plusSeconds(5));
        System.out.println("Passed — One-time and recurring execution");
    }
}
