package com.systemdesign.lld.coffee.templatemethod;

import com.systemdesign.lld.coffee.CoffeeVendingMachine;
import com.systemdesign.lld.coffee.extensions.Recipe;

public abstract class Coffee {
    public abstract Recipe recipe();

    public final int prepare(CoffeeVendingMachine machine, int cash) {
        Recipe drink = recipe();
        synchronized (machine) {
            machine.add(drink);
            return machine.brew(drink.name(), cash);
        }
    }
}
