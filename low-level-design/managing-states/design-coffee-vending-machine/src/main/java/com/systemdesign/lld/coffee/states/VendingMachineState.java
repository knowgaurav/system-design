package com.systemdesign.lld.coffee.states;

public interface VendingMachineState {
    String name();

    boolean allows(VendingMachineState next);
}
