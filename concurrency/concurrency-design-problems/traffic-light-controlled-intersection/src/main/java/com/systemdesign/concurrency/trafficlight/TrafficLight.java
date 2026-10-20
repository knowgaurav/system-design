package com.systemdesign.concurrency.trafficlight;

import java.util.concurrent.locks.ReentrantLock;

public final class TrafficLight {
    private final ReentrantLock intersection = new ReentrantLock(true);
    private int green = 1;

    public void carArrived(int road, Runnable turnGreen, Runnable cross) throws InterruptedException {
        if (road != 1 && road != 2) throw new IllegalArgumentException();
        intersection.lockInterruptibly();
        try {
            if (road != green) {
                turnGreen.run();
                green = road;
            }
            cross.run();
        } finally {
            intersection.unlock();
        }
    }
}
