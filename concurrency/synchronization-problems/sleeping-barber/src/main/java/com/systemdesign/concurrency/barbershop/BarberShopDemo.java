package com.systemdesign.concurrency.barbershop;

import java.util.ArrayList;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

public final class BarberShopDemo {
    public static void main(String[] args) throws Exception {
        try (var shop = new BarberShop(4, 2)) {
            var served = new AtomicInteger();
            var tickets = new ArrayList<Future<?>>();
            for (int i = 0; i < 6; i++) tickets.add(shop.visit(served::incrementAndGet).orElseThrow());
            for (var ticket : tickets) ticket.get();
            System.out.println("Haircuts = " + served.get());
        }
    }
}
