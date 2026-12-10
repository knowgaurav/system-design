package com.systemdesign.lld.coffee.states;

public final class PaidState implements VendingMachineState {
    public String name() {
        return "Paid";
    }

    public boolean allows(VendingMachineState next) {
        return next instanceof ReadyState;
    }
}
