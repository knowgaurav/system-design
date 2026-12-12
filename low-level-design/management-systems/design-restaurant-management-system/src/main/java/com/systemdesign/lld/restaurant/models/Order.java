package com.systemdesign.lld.restaurant.models;

import com.systemdesign.lld.restaurant.states.ServedState;

import java.util.List;

public record Order(int table, List<OrderItem> items) {
    public Order {
        items = List.copyOf(items);
    }

    public Bill bill() {
        if (items.stream().anyMatch(i -> !(i.state() instanceof ServedState))) {
            throw new IllegalStateException("Awaiting food");
        }
        return new Bill(table, items.stream().map(OrderItem::dish).toList());
    }
}
