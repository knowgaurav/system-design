package com.systemdesign.lld.stockexchange.models;

import com.systemdesign.lld.stockexchange.enums.TransactionType;
import com.systemdesign.lld.stockexchange.extensions.Execution;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.PriorityQueue;

/** Price-time priority for one symbol. Trades execute at the resting order's price. */
public final class OrderBook {
    private static final class Order {
        final long id, price;
        int remaining;

        Order(long id, long price, int quantity) {
            this.id = id;
            this.price = price;
            remaining = quantity;
        }
    }

    private static final Comparator<Order> PRICE = Comparator.comparingLong(o -> o.price);
    private final PriorityQueue<Order> buys =
            new PriorityQueue<>(PRICE.reversed().thenComparingLong(o -> o.id));
    private final PriorityQueue<Order> sells =
            new PriorityQueue<>(PRICE.thenComparingLong(o -> o.id));
    private long sequence;

    public synchronized Execution submit(TransactionType side, long price, int quantity) {
        if (side == null || price < 1 || quantity < 1) {
            throw new IllegalArgumentException("Invalid limit order");
        }
        boolean buy = side == TransactionType.BUY;
        var opposite = buy ? sells : buys;
        Order incoming = new Order(++sequence, price, quantity);
        var trades = new ArrayList<Trade>();
        while (incoming.remaining > 0 && !opposite.isEmpty()) {
            Order best = opposite.element();
            if (buy ? best.price > price : best.price < price) {
                break;
            }
            int filled = Math.min(incoming.remaining, best.remaining);
            trades.add(
                    new Trade(
                            buy ? incoming.id : best.id,
                            buy ? best.id : incoming.id,
                            best.price,
                            filled));
            incoming.remaining -= filled;
            best.remaining -= filled;
            if (best.remaining == 0) {
                opposite.remove();
            }
        }
        if (incoming.remaining > 0) {
            (buy ? buys : sells).add(incoming);
        }
        return new Execution(incoming.id, incoming.remaining, trades);
    }

    public synchronized boolean cancel(long id) {
        return buys.removeIf(o -> o.id == id) || sells.removeIf(o -> o.id == id);
    }
}
