package com.systemdesign.lld.amazon.states;

public final class DeliveredState implements OrderState {
    public String name() {
        return "Delivered";
    }

    public boolean allows(OrderState next) {
        return false;
    }
}
