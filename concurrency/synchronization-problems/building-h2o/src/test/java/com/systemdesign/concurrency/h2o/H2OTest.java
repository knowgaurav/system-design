package com.systemdesign.concurrency.h2o;

import java.util.concurrent.CountDownLatch;

import static com.systemdesign.concurrency.h2o.H2ODemo.race;

public final class H2OTest {

    private static void check(boolean ok) {
        if (!ok) throw new AssertionError("Invariant failed");
    }

    public static void main(String[] args) throws Exception {
        balancedGroups();
        oneMolecule();
        oxygenArrivesLast();
        System.out.println("Passed 3 checks for H2O");
    }

    private static void balancedGroups() throws Exception {
        check(H2ODemo.combine(60).equals("HHO".repeat(60)));
    }

    private static void oneMolecule() throws Exception {
        check(H2ODemo.combine(1).equals("HHO"));
    }

    private static void oxygenArrivesLast() throws Exception {
        var water = new H2O();
        var entered = new CountDownLatch(2);
        var atoms = new StringBuffer();
        race(3, i -> () -> {
            if (i < 2) {
                synchronized (water) {
                    entered.countDown();
                    water.hydrogen(() -> atoms.append('H'));
                }
            } else {
                // Oxygen can acquire the monitor only after both hydrogen calls have waited.
                entered.await();
                water.oxygen(() -> atoms.append('O'));
            }
        });
        check(atoms.toString().equals("HHO"));
    }
}
