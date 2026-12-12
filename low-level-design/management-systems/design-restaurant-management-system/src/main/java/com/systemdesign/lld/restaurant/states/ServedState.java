package com.systemdesign.lld.restaurant.states;

public final class ServedState implements OrderItemState {
    public String name() {
        return "Served";
    }

    public boolean allows(OrderItemState next) {
        return false;
    }
}
