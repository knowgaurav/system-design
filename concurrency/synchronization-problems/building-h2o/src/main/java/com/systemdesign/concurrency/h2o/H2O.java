package com.systemdesign.concurrency.h2o;

public final class H2O {
    private int hydrogenWaiting;
    private int oxygenWaiting;
    private int remaining;

    public void hydrogen(Runnable release) throws InterruptedException {
        bond(true, release);
    }

    public void oxygen(Runnable release) throws InterruptedException {
        bond(false, release);
    }

    private synchronized void bond(boolean hydrogen, Runnable release) throws InterruptedException {
        if (hydrogen) hydrogenWaiting++;
        else oxygenWaiting++;
        try {
            while (true) {
                if (remaining == 0 && hydrogenWaiting >= 2 && oxygenWaiting >= 1) {
                    remaining = 3;
                    // Oxygen may open the batch while both hydrogens are asleep.
                    notifyAll();
                }
                if (remaining > 0 && hydrogen == (remaining > 1)) break;
                wait();
            }
            release.run();
            remaining--;
        } finally {
            if (hydrogen) hydrogenWaiting--;
            else oxygenWaiting--;
            notifyAll();
        }
    }
}
