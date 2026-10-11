package com.systemdesign.concurrency.santaclaus;

import java.util.ArrayList;
import java.util.concurrent.Future;

import static com.systemdesign.concurrency.santaclaus.SantaClausDemo.race;

public final class SantaClausTest {

    private static void check(boolean ok) {
        if (!ok) throw new AssertionError("Invariant failed");
    }

    public static void main(String[] args) throws Exception {
        priorityAndBatches();
        simultaneousArrivals();
        System.out.println("Passed 2 checks for SantaClaus");
    }

    private static void priorityAndBatches() throws Exception {
        var shop = new SantaClaus();
        var tickets = new ArrayList<Future<SantaClaus.Group>>();
        for (int i = 0; i < 15; i++) {
            tickets.add(shop.arrive(i < 6 ? SantaClaus.Group.ELVES : SantaClaus.Group.REINDEER));
        }
        check(shop.serve(g -> {}) == SantaClaus.Group.REINDEER);
        check(!tickets.get(0).isDone() && tickets.get(14).isDone());
        shop.serve(g -> {});
        check(tickets.get(2).isDone() && !tickets.get(3).isDone());
        shop.serve(g -> {});
        for (var ticket : tickets) check(ticket.isDone());
    }

    private static void simultaneousArrivals() throws Exception {
        var shop = new SantaClaus();
        race(10, i -> () -> {
            if (i == 9) shop.serve(g -> check(g == SantaClaus.Group.REINDEER));
            else check(shop.arrive(SantaClaus.Group.REINDEER).get() == SantaClaus.Group.REINDEER);
        });
    }
}
