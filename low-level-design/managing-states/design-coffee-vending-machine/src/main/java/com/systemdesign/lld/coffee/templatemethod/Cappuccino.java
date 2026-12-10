package com.systemdesign.lld.coffee.templatemethod;

import com.systemdesign.lld.coffee.extensions.Drink;
import com.systemdesign.lld.coffee.extensions.Recipe;
import com.systemdesign.lld.coffee.factory.CoffeeFactory;

import java.util.Map;

public final class Cappuccino extends Coffee {
    public Recipe recipe() {
        return Drink.add(CoffeeFactory.espresso(), new Recipe("Foam", 50, Map.of("milk", 60)));
    }
}
