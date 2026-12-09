package com.systemdesign.lld.atm.enums;

public enum Denomination {
    TEN(10),
    TWENTY(20),
    FIFTY(50),
    HUNDRED(100);
    public final int value;

    Denomination(int value) {
        this.value = value;
    }
}
