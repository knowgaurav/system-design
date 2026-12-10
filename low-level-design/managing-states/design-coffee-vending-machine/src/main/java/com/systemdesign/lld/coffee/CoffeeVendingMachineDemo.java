package com.systemdesign.lld.coffee;

import com.systemdesign.lld.coffee.enums.CoffeeType;
import com.systemdesign.lld.coffee.enums.ToppingType;
import com.systemdesign.lld.coffee.extensions.Recipe;
import com.systemdesign.lld.coffee.factory.CoffeeFactory;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public final class CoffeeVendingMachineDemo {
    public static void main(String[] args) throws Exception {
        var machine = new CoffeeVendingMachine();
        machine.add(new Recipe("Shot", 80, Map.of("coffee", 1)));
        machine.refill("coffee", 2);
        machine.monitor("coffee", 1);
        System.out.println("Paid = " + machine.payByCard("Shot", List.of(), price -> true));
        System.out.println("Refill = " + machine.alerts());

        var cup = CoffeeFactory.create(CoffeeType.LATTE, ToppingType.CARAMEL);
        System.out.println(cup.recipe().name() + " " + new TreeMap<>(cup.recipe().ingredients()));
    }
}
