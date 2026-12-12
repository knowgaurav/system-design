package com.systemdesign.lld.library.states;

public final class OnHoldState implements ItemState {
    public String name() {
        return "OnHold";
    }

    public boolean allows(ItemState next) {
        return next instanceof AvailableState || next instanceof CheckedOutState;
    }
}
