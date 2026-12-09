package com.systemdesign.lld.atm.states;

import com.systemdesign.lld.atm.enums.ATMState;
import com.systemdesign.lld.atm.enums.TransactionType;

@FunctionalInterface
public interface ATMStateHandler {
    ATMState state();

    default boolean permits(TransactionType operation) {
        return state() == ATMState.AUTHENTICATED;
    }
}
