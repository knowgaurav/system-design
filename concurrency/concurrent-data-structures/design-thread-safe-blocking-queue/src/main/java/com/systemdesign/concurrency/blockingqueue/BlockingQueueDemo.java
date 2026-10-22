package com.systemdesign.concurrency.blockingqueue;

public final class BlockingQueueDemo {
    public static void main(String[] args) throws Exception {
        var queue = new BlockingQueue<Integer>(1);
        queue.put(10);
        System.out.println("Second offer = " + queue.offer(20));
        System.out.println("Head = " + queue.take());
    }
}
