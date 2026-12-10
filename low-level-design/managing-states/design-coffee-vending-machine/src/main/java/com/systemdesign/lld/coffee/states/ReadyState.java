package com.systemdesign.lld.coffee.states;

public final class ReadyState implements VendingMachineState {
    public String name() {
        return "Ready";
    }

    public boolean allows(VendingMachineState next) {
        return next instanceof SelectingState;
    }
}
