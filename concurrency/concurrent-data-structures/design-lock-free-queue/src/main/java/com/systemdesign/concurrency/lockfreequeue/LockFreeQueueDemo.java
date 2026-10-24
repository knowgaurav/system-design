package com.systemdesign.concurrency.lockfreequeue;

public final class LockFreeQueueDemo {
    public static void main(String[] args) throws Exception {
        var queue = new LockFreeQueue<String>();
        queue.enqueue("A");
        queue.enqueue("B");
        System.out.println(queue.dequeue() + " " + queue.dequeue());
        System.out.println("Empty = " + queue.isEmpty());
    }
}
