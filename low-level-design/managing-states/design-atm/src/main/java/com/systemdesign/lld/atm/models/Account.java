package com.systemdesign.lld.atm.models;

import com.systemdesign.lld.atm.extensions.AccountProvider;

public interface Account extends AccountProvider.Account {
    void submit(String reference, int amount);

    void clear(String reference);
}
