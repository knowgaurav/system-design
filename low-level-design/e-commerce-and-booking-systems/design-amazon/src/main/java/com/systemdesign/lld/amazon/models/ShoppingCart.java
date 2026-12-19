package com.systemdesign.lld.amazon.models;

import com.systemdesign.lld.amazon.OnlineShoppingSystem;
import com.systemdesign.lld.amazon.strategies.PaymentStrategy;

import java.util.HashMap;
import java.util.Map;

public final class ShoppingCart {
    private final Map<String, Integer> items = new HashMap<>();

    public synchronized void add(String sku, int n) {
        if (n < 1) {
            throw new IllegalArgumentException();
        }
        items.merge(sku, n, Math::addExact);
    }

    public synchronized void save(String user, String sku, OnlineShoppingSystem shop) {
        if (!items.containsKey(sku)) {
            throw new IllegalArgumentException();
        }
        shop.wish(user, sku);
        items.remove(sku);
    }

    public synchronized Order pay(
            String user, OnlineShoppingSystem shop, boolean gift, PaymentStrategy payment) {
        var order = shop.purchase(user, Map.copyOf(items), gift, payment);
        items.clear();
        return order;
    }

    public synchronized void add(CartItem item) {
        add(item.product().sku(), item.units());
    }
}
