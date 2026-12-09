package com.systemdesign.lld.atm.states;

import com.systemdesign.lld.atm.enums.ATMState;

public final class AuthenticatedState implements ATMStateHandler {
    public ATMState state() {
        return ATMState.AUTHENTICATED;
    }
}
