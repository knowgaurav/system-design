package com.systemdesign.lld.stockexchange.states;

public final class PartiallyFilledState implements OrderState {
    public String name() {
        return "PartiallyFilled";
    }

    public boolean allows(OrderState next) {
        return next instanceof PartiallyFilledState
                || next instanceof FilledState
                || next instanceof CancelledState;
    }
}
