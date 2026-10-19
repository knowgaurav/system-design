package com.systemdesign.concurrency.connectionpool;

public final class ConnectionPoolDemo {
    public static void main(String[] args) throws Exception {
        try (var pool = new ConnectionPool(1)) {
            int id = pool.acquire(0);
            System.out.println("While leased = " + pool.acquire(0));
            pool.release(id);
            System.out.println("Free = " + pool.available());
        }
    }
}
