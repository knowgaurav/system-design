package com.systemdesign.lld.atm.states;

import com.systemdesign.lld.atm.enums.ATMState;

public final class CardInsertedState implements ATMStateHandler {
    public ATMState state() {
        return ATMState.AWAITING_PIN;
    }
}
