package com.systemdesign.lld.restaurant.models;

import com.systemdesign.lld.restaurant.states.PreparingState;
import com.systemdesign.lld.restaurant.states.ReadyForPickupState;

public record Chef(String name) implements Staff {
    public void prepare(OrderItem item) {
        item.advance(new PreparingState());
    }

    public void ready(OrderItem item) {
        item.advance(new ReadyForPickupState());
    }
}
