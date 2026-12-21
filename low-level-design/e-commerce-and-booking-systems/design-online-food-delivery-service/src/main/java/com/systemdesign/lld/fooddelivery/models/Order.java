package com.systemdesign.lld.fooddelivery.models;

import com.systemdesign.lld.fooddelivery.enums.OrderStatus;

import java.util.Map;

public record Order(
        long id,
        String customer,
        String restaurant,
        Map<String, Integer> items,
        long total,
        String courier,
        Stage stage) {
    public enum Stage {
        PLACED,
        PREPARING,
        READY,
        IN_TRANSIT,
        DELIVERED,
        CANCELLED
    }

    public Order {
        items = Map.copyOf(items);
    }

    public OrderStatus status() {
        return OrderStatus.valueOf(stage.name());
    }
}
