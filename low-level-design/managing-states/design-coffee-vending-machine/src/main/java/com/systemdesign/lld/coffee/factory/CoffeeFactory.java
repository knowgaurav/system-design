package com.systemdesign.lld.coffee.factory;

import com.systemdesign.lld.coffee.decorator.CaramelSyrupDecorator;
import com.systemdesign.lld.coffee.decorator.ExtraSugarDecorator;
import com.systemdesign.lld.coffee.enums.CoffeeType;
import com.systemdesign.lld.coffee.enums.ToppingType;
import com.systemdesign.lld.coffee.extensions.Drink;
import com.systemdesign.lld.coffee.extensions.Recipe;
import com.systemdesign.lld.coffee.templatemethod.Cappuccino;
import com.systemdesign.lld.coffee.templatemethod.Coffee;
import com.systemdesign.lld.coffee.templatemethod.Espresso;
import com.systemdesign.lld.coffee.templatemethod.Latte;

import java.util.Map;

public final class CoffeeFactory {
    private CoffeeFactory() {}

    public static Recipe espresso() {
        return new Recipe("Espresso", 120, Map.of("beans", 8, "water", 30));
    }

    public static Recipe latte() {
        return Drink.add(espresso(), new Recipe("Milk", 40, Map.of("milk", 100)));
    }

    public static Coffee create(CoffeeType type, ToppingType... extras) {
        Coffee cup =
                switch (type) {
                    case LATTE -> new Latte();
                    case CAPPUCCINO -> new Cappuccino();
                    case ESPRESSO -> new Espresso();
                };
        for (var topping : extras) {
            cup =
                    topping == ToppingType.CARAMEL
                            ? new CaramelSyrupDecorator(cup)
                            : new ExtraSugarDecorator(cup);
        }
        return cup;
    }
}
