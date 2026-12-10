package com.systemdesign.lld.coffee.states;

public final class SelectingState implements VendingMachineState {
    public String name() {
        return "Selecting";
    }

    public boolean allows(VendingMachineState next) {
        return next instanceof PaidState || next instanceof ReadyState;
    }
}
