package com.systemdesign.lld.amazon.services;

import com.systemdesign.lld.amazon.OnlineShoppingSystem;
import com.systemdesign.lld.amazon.models.Order;

public record OrderService(OnlineShoppingSystem shop) {
    public Order ship(long id) {
        return shop.update(id, Order.Status.SHIPPED);
    }

    public Order deliver(long id) {
        return shop.update(id, Order.Status.DELIVERED);
    }
}
