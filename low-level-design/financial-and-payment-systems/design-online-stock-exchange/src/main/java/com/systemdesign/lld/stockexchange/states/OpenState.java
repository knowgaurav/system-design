package com.systemdesign.lld.stockexchange.states;

public final class OpenState implements OrderState {
    public String name() {
        return "Open";
    }

    public boolean allows(OrderState next) {
        return next instanceof PartiallyFilledState
                || next instanceof FilledState
                || next instanceof CancelledState
                || next instanceof FailedState;
    }
}
