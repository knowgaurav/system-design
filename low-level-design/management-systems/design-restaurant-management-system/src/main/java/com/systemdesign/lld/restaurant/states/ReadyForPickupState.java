package com.systemdesign.lld.restaurant.states;

public final class ReadyForPickupState implements OrderItemState {
    public String name() {
        return "ReadyForPickup";
    }

    public boolean allows(OrderItemState next) {
        return next instanceof ServedState;
    }
}
