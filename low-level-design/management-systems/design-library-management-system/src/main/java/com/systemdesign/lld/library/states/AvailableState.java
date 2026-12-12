package com.systemdesign.lld.library.states;

public final class AvailableState implements ItemState {
    public String name() {
        return "Available";
    }

    public boolean allows(ItemState next) {
        return next instanceof CheckedOutState || next instanceof OnHoldState;
    }
}
