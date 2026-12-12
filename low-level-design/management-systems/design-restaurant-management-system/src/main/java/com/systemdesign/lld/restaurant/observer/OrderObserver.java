package com.systemdesign.lld.restaurant.observer;

import com.systemdesign.lld.restaurant.models.OrderItem;

@FunctionalInterface
public interface OrderObserver {
    void changed(OrderItem item);
}
