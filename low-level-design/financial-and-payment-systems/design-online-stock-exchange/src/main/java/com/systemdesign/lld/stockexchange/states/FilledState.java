package com.systemdesign.lld.stockexchange.states;

public final class FilledState implements OrderState {
    public String name() {
        return "Filled";
    }

    public boolean allows(OrderState next) {
        return false;
    }
}
