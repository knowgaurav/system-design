package com.systemdesign.lld.vendingmachine.states;

import com.systemdesign.lld.vendingmachine.extensions.SaleState;

public final class ItemSelectedState implements VendingMachineState {
    public SaleState phase() {
        return SaleState.SELECTED;
    }
}
