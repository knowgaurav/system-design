package com.systemdesign.lld.library.states;

public final class CheckedOutState implements ItemState {
    public String name() {
        return "CheckedOut";
    }

    public boolean allows(ItemState next) {
        return next instanceof AvailableState || next instanceof OnHoldState;
    }
}
