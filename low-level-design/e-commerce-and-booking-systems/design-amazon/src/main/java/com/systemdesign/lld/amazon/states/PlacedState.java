package com.systemdesign.lld.amazon.states;

public final class PlacedState implements OrderState {
    public String name() {
        return "Placed";
    }

    public boolean allows(OrderState next) {
        return next instanceof ShippedState || next instanceof CancelledState;
    }
}
