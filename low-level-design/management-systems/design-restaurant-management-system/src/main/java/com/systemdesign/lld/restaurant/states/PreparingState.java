package com.systemdesign.lld.restaurant.states;

public final class PreparingState implements OrderItemState {
    public String name() {
        return "Preparing";
    }

    public boolean allows(OrderItemState next) {
        return next instanceof ReadyForPickupState;
    }
}
