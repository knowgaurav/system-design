package com.systemdesign.lld.amazon.states;

public final class ShippedState implements OrderState {
    public String name() {
        return "Shipped";
    }

    public boolean allows(OrderState next) {
        return next instanceof DeliveredState;
    }
}
