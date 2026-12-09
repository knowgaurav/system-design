package com.systemdesign.lld.vendingmachine.enums;

public enum Coin {
    PENNY(1),
    NICKEL(5),
    DIME(10),
    QUARTER(25);
    public final int cents;

    Coin(int value) {
        cents = value;
    }
}
