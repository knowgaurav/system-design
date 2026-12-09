package com.systemdesign.lld.vendingmachine.states;

import com.systemdesign.lld.vendingmachine.extensions.SaleState;

@FunctionalInterface
public interface VendingMachineState {
    SaleState phase();

    default boolean paid() {
        return phase() == SaleState.READY;
    }
}
