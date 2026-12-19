package com.systemdesign.lld.amazon.models;

import com.systemdesign.lld.amazon.enums.OrderStatus;
import com.systemdesign.lld.amazon.states.CancelledState;
import com.systemdesign.lld.amazon.states.DeliveredState;
import com.systemdesign.lld.amazon.states.OrderState;
import com.systemdesign.lld.amazon.states.PlacedState;
import com.systemdesign.lld.amazon.states.ShippedState;

import java.util.Map;

public record Order(long id, String buyer, Map<String, Integer> items, long total, Status status) {
    public enum Status {
        PLACED,
        SHIPPED,
        DELIVERED,
        CANCELLED
    }

    public Order {
        items = Map.copyOf(items);
    }

    public OrderStatus orderStatus() {
        return OrderStatus.valueOf(status.name());
    }

    public static OrderState state(Status status) {
        return switch (status) {
            case PLACED -> new PlacedState();
            case SHIPPED -> new ShippedState();
            case DELIVERED -> new DeliveredState();
            case CANCELLED -> new CancelledState();
        };
    }
}
