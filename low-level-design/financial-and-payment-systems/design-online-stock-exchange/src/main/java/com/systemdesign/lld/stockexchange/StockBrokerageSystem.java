package com.systemdesign.lld.stockexchange;

import com.systemdesign.lld.stockexchange.enums.TransactionType;
import com.systemdesign.lld.stockexchange.exceptions.InsufficientFundsException;
import com.systemdesign.lld.stockexchange.exceptions.InsufficientStockException;
import com.systemdesign.lld.stockexchange.models.Account;
import com.systemdesign.lld.stockexchange.models.Order;
import com.systemdesign.lld.stockexchange.observer.StockObserver;
import com.systemdesign.lld.stockexchange.strategy.ExecutionStrategy;
import com.systemdesign.lld.stockexchange.strategy.LimitOrderStrategy;
import com.systemdesign.lld.stockexchange.strategy.MarketOrderStrategy;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

public final class StockBrokerageSystem {
    private final Map<String, Account> accounts = new HashMap<>();
    private final Map<Long, Order> pending = new TreeMap<>();
    private final Map<String, Long> quotes = new HashMap<>();
    private final Map<String, List<StockObserver>> watches = new HashMap<>();
    private long sequence;

    public synchronized Account open(String name, long cash) {
        var a = new Account(cash);
        if (accounts.putIfAbsent(name, a) != null) {
            throw new IllegalArgumentException();
        }
        return a;
    }

    public synchronized void watch(String symbol, long threshold, StockObserver observer) {
        watches.computeIfAbsent(symbol, k -> new ArrayList<>())
                .add(
                        (s, p) -> {
                            if (p >= threshold) {
                                observer.price(s, p);
                            }
                        });
    }

    public synchronized long place(Order order) {
        if (!accounts.containsKey(order.user())) {
            throw new IllegalArgumentException();
        }
        long id = ++sequence;
        pending.put(id, order);
        if (quotes.containsKey(order.symbol())) {
            try {
                fill(id, quotes.get(order.symbol()));
            } catch (RuntimeException failure) {
                pending.remove(id);
                throw failure;
            }
        }
        return id;
    }

    private void fill(long id, long price) {
        Order o = pending.get(id);
        if (o.stop() > 0) {
            if (o.side() == TransactionType.SELL ? price > o.stop() : price < o.stop()) {
                return;
            }
            o = o.triggered();
            pending.put(id, o);
        }
        ExecutionStrategy strategy =
                o.limit() == 0 ? new MarketOrderStrategy() : new LimitOrderStrategy();
        if (!strategy.matches(o, price)) {
            return;
        }
        pending.remove(id);
        accounts.get(o.user()).fill(o.side(), o.units(), price, o.symbol());
    }

    public void quote(String symbol, long price) {
        if (price <= 0) {
            throw new IllegalArgumentException();
        }
        List<StockObserver> observers;
        synchronized (this) {
            quotes.put(symbol, price);
            for (long id : List.copyOf(pending.keySet())) {
                if (pending.get(id).symbol().equals(symbol)) {
                    try {
                        fill(id, price);
                    } catch (InsufficientStockException | InsufficientFundsException declined) {
                        rejected.add(id);
                    }
                }
            }
            observers = List.copyOf(watches.getOrDefault(symbol, List.of()));
        }
        observers.forEach(o -> o.price(symbol, price));
    }

    private final Set<Long> rejected = new HashSet<>();

    public synchronized boolean failed(long id) {
        return rejected.contains(id);
    }

    public synchronized boolean cancel(long id) {
        return pending.remove(id) != null;
    }
}
