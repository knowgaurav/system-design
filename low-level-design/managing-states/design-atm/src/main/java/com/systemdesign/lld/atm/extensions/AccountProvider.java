package com.systemdesign.lld.atm.extensions;

import com.systemdesign.lld.atm.models.Account;

/** A bank adapter authenticates a card and returns an account for this session. */
public interface AccountProvider {
    Account authenticate(String card, String pin);

    interface Account {
        long balance();

        boolean debit(int amount);

        void credit(int amount);
    }
}
