package com.systemdesign.lld.atm.handlers;

import com.systemdesign.lld.atm.core.CashDispenser;
import com.systemdesign.lld.atm.enums.Denomination;

import java.util.Map;
import java.util.function.IntPredicate;

public record DenominationHandler(CashDispenser dispenser) implements CashHandler {
    public void load(Denomination unit, int count) {
        dispenser.refill(unit.value, count);
    }

    public Map<Integer, Integer> withdraw(int amount, IntPredicate authorize) {
        return dispenser.dispense(amount, authorize);
    }
}
