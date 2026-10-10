package com.systemdesign.concurrency.smokers;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

public final class Smokers {
    public enum Ingredient { PAPER, MATCHES, TOBACCO }

    private final Set<Ingredient> table = new HashSet<>();

    public synchronized void place(Ingredient a, Ingredient b) throws InterruptedException {
        Objects.requireNonNull(a);
        Objects.requireNonNull(b);
        if (a == b) throw new IllegalArgumentException();
        while (!table.isEmpty()) wait();
        table.add(a);
        table.add(b);
        notifyAll();
    }

    public synchronized void take(Ingredient owned, Runnable use) throws InterruptedException {
        Objects.requireNonNull(owned);
        while (table.size() != 2 || table.contains(owned)) wait();
        try {
            use.run();
        } finally {
            table.clear();
            notifyAll();
        }
    }
}
