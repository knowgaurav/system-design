package com.systemdesign.lld.stockexchange.states;

public final class FailedState implements OrderState {
    public String name() {
        return "Failed";
    }

    public boolean allows(OrderState next) {
        return false;
    }
}
