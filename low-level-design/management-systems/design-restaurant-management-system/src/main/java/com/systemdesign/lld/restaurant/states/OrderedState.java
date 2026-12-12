package com.systemdesign.lld.restaurant.states;

public final class OrderedState implements OrderItemState {
    public String name() {
        return "Ordered";
    }

    public boolean allows(OrderItemState next) {
        return next instanceof PreparingState;
    }
}
