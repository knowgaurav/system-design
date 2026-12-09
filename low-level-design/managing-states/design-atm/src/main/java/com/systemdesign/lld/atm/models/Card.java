package com.systemdesign.lld.atm.models;

import com.systemdesign.lld.atm.exceptions.ATMException;

public record Card(String number) {
    public Card {
        if (number.isBlank()) {
            throw new ATMException("Missing card number");
        }
    }
}
