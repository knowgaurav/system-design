package com.systemdesign.lld.stockexchange.states;

public final class CancelledState implements OrderState {
    public String name() {
        return "Cancelled";
    }

    public boolean allows(OrderState next) {
        return false;
    }
}
