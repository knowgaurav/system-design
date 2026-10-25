package com.systemdesign.concurrency.concurrentpriorityqueue;

import java.util.concurrent.ConcurrentHashMap;

import static com.systemdesign.concurrency.concurrentpriorityqueue.ConcurrentPriorityQueueDemo.race;

public final class ConcurrentPriorityQueueTest {

    private static void check(boolean ok) {
        if (!ok) throw new AssertionError("Invariant failed");
    }

    public static void main(String[] args) throws Exception {
        duplicatePriorities();
        competingConsumers();
        System.out.println("Passed 2 checks for ConcurrentPriorityQueue");
    }

    private static void duplicatePriorities() throws Exception {
        var q = new ConcurrentPriorityQueue<Integer>();
        race(90, i -> () -> q.insert(i % 3));
        check(q.size() == 90 && q.peek() == 0);
        for (int i = 0; i < 90; i++) check(q.extractMin() == i / 30);
        check(q.extractMin() == null);
    }

    private static void competingConsumers() throws Exception {
        var q = new ConcurrentPriorityQueue<Integer>();
        for (int i = 0; i < 80; i++) q.insert(i);
        var seen = ConcurrentHashMap.<Integer>newKeySet();
        race(80, i -> () -> check(seen.add(q.extractMin())));
        check(q.isEmpty() && seen.size() == 80);
    }
}
