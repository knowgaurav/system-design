package com.systemdesign.lld.restaurant.models;

import com.systemdesign.lld.restaurant.states.ServedState;

public record Waiter(String name) implements Staff {
    public void serve(OrderItem item) {
        item.advance(new ServedState());
    }
}
