package com.systemdesign.concurrency.santaclaus;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Future;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Consumer;

public final class SantaClaus {
    public enum Group { REINDEER, ELVES }

    private final ArrayDeque<CompletableFuture<Group>> deer = new ArrayDeque<>();
    private final ArrayDeque<CompletableFuture<Group>> elves = new ArrayDeque<>();
    private final ReentrantLock santa = new ReentrantLock();

    public synchronized Future<Group> arrive(Group group) {
        Objects.requireNonNull(group);
        var ticket = new CompletableFuture<Group>();
        (group == Group.REINDEER ? deer : elves).addLast(ticket);
        notifyAll();
        return ticket.copy();
    }

    public Group serve(Consumer<Group> work) throws InterruptedException {
        santa.lockInterruptibly();
        try {
            var batch = new ArrayList<CompletableFuture<Group>>();
            Group group = select(batch);
            try {
                work.accept(group);
                batch.forEach(ticket -> ticket.complete(group));
                return group;
            } catch (RuntimeException | Error e) {
                batch.forEach(ticket -> ticket.completeExceptionally(e));
                throw e;
            }
        } finally {
            santa.unlock();
        }
    }

    private synchronized Group select(List<CompletableFuture<Group>> batch) throws InterruptedException {
        while (deer.size() < 9 && elves.size() < 3) wait();
        boolean deliver = deer.size() >= 9;
        var line = deliver ? deer : elves;
        for (int i = 0; i < (deliver ? 9 : 3); i++) batch.add(line.removeFirst());
        return deliver ? Group.REINDEER : Group.ELVES;
    }
}
