package com.systemdesign.lld.amazon.states;

public final class CancelledState implements OrderState {
    public String name() {
        return "Cancelled";
    }

    public boolean allows(OrderState next) {
        return false;
    }
}
