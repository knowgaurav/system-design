package com.systemdesign.lld.shoppingcart;

import com.systemdesign.lld.shoppingcart.models.CartItem;
import com.systemdesign.lld.shoppingcart.models.Product;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Merge quantities by SKU, update or remove lines and calculate the checkout total in cents. */
public final class Cart {
    private final Map<String, CartItem> lines = new LinkedHashMap<>();

    public synchronized void add(Product product, int quantity) {
        if (quantity < 1) {
            throw new IllegalArgumentException("Invalid quantity");
        }
        CartItem previous = lines.get(product.sku());
        if (previous != null) {
            if (!previous.product().equals(product)) {
                throw new IllegalArgumentException("Price mismatch");
            }
            quantity = Math.addExact(previous.quantity(), quantity);
        }
        lines.put(product.sku(), new CartItem(product, quantity));
    }

    public synchronized void update(String sku, int quantity) {
        var line = lines.get(sku);
        if (line == null) {
            throw new IllegalArgumentException("Unknown item");
        }
        if (quantity == 0) {
            lines.remove(sku);
        } else {
            lines.put(sku, new CartItem(line.product(), quantity));
        }
    }

    public synchronized List<CartItem> items() {
        return List.copyOf(lines.values());
    }

    public synchronized long subtotal() {
        return lines.values().stream().mapToLong(CartItem::total).reduce(0L, Math::addExact);
    }

    public synchronized long total(java.util.function.LongUnaryOperator discount) {
        long gross = subtotal(), saving = discount.applyAsLong(gross);
        if (saving < 0 || saving > gross) {
            throw new IllegalArgumentException("Invalid discount");
        }
        return gross - saving;
    }
}
