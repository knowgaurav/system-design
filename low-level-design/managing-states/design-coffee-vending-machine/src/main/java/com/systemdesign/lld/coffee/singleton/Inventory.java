package com.systemdesign.lld.coffee.singleton;

import com.systemdesign.lld.coffee.CoffeeVendingMachine;
import com.systemdesign.lld.coffee.enums.Ingredient;

import java.util.Locale;

public final class Inventory {
    private static final Inventory INSTANCE = new Inventory();

    private Inventory() {}

    public static Inventory instance() {
        return INSTANCE;
    }

    public void supply(CoffeeVendingMachine machine, Ingredient item, int units) {
        machine.refill(item.name().toLowerCase(Locale.ROOT), units);
    }
}
