package com.systemdesign.lld.shoppingcart;

import com.systemdesign.lld.shoppingcart.enums.CartStatus;
import com.systemdesign.lld.shoppingcart.enums.DiscountType;
import com.systemdesign.lld.shoppingcart.exceptions.CartException;
import com.systemdesign.lld.shoppingcart.models.CartItem;
import com.systemdesign.lld.shoppingcart.models.Product;
import com.systemdesign.lld.shoppingcart.observers.CartObserver;
import com.systemdesign.lld.shoppingcart.strategies.BuyXGetYFreeStrategy;
import com.systemdesign.lld.shoppingcart.strategies.DiscountStrategy;
import com.systemdesign.lld.shoppingcart.strategies.FlatAmountDiscountStrategy;
import com.systemdesign.lld.shoppingcart.strategies.PercentageDiscountStrategy;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.CopyOnWriteArrayList;

public final class ShoppingCartService {
    private final Cart cart = new Cart();
    private final Map<String, DiscountStrategy> coupons = new HashMap<>();
    private final Map<String, CartItem> saved = new TreeMap<>();
    private final List<CartObserver> observers = new CopyOnWriteArrayList<>();
    private final Duration ttl;
    private Instant last;
    private CartStatus status = CartStatus.ACTIVE;

    public ShoppingCartService(Instant now, Duration ttl) {
        if (!ttl.isPositive()) {
            throw new IllegalArgumentException();
        }
        this.ttl = ttl;
        last = now;
    }

    public void observe(CartObserver o) {
        observers.add(o);
    }

    public synchronized CartStatus status(Instant now) {
        if (status == CartStatus.ACTIVE && !now.isBefore(last.plus(ttl))) {
            status = CartStatus.ABANDONED;
            observers.forEach(o -> o.onEvent(status));
        }
        return status;
    }

    private void active(Instant now) {
        if (now.isBefore(last) || status(now) != CartStatus.ACTIVE) {
            throw new IllegalStateException("Closed or stale");
        }
    }

    public synchronized void add(Product p, int n, Instant now) {
        active(now);
        cart.add(p, n);
        last = now;
    }

    public synchronized void coupon(String code, DiscountStrategy policy) {
        coupons.put(code, policy);
    }

    public synchronized void save(String sku, Instant now) {
        active(now);
        var line =
                cart.items().stream()
                        .filter(i -> i.product().sku().equals(sku))
                        .findFirst()
                        .orElseThrow();
        saved.put(sku, line);
        cart.update(sku, 0);
        last = now;
    }

    public synchronized List<CartItem> wishlist() {
        return List.copyOf(saved.values());
    }

    public synchronized void restore(String sku, Instant now) {
        active(now);
        var line = saved.get(sku);
        if (line == null) {
            throw new CartException("Missing item");
        }
        add(line.product(), line.quantity(), now);
        saved.remove(sku);
    }

    public synchronized long checkout(List<String> codes, Instant now) {
        active(now);
        long total = cart.subtotal();
        if (Set.copyOf(codes).size() != codes.size()) {
            throw new CartException("Repeated coupon");
        }
        for (String code : codes) {
            var policy = coupons.get(code);
            if (policy == null) {
                throw new CartException("Unknown coupon");
            }
            long discount = policy.saving(total, cart.items());
            if (discount < 0 || discount > total) {
                throw new CartException("Invalid discount");
            }
            total -= discount;
        }
        status = CartStatus.CHECKED_OUT;
        observers.forEach(o -> o.onEvent(status));
        return total;
    }

    public synchronized void coupon(String code, DiscountType type, int amount) {
        if (amount <= 0) {
            throw new CartException("Invalid amount");
        }
        coupon(
                code,
                switch (type) {
                    case PERCENT -> new PercentageDiscountStrategy(amount);
                    case FLAT -> new FlatAmountDiscountStrategy(amount);
                    case FREE_UNITS -> new BuyXGetYFreeStrategy(amount, 1);
                });
    }
}
