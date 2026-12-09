package com.systemdesign.lld.atm;

import java.util.Map;

interface CashHandler {
    void setNextHandler(CashHandler handler);
    void dispense(int amount, Map<Denomination, Integer> result);
}
