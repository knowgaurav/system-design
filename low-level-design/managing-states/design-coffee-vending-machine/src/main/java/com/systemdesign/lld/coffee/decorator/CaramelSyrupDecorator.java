package com.systemdesign.lld.coffee.decorator;

import com.systemdesign.lld.coffee.extensions.Recipe;
import com.systemdesign.lld.coffee.templatemethod.Coffee;

import java.util.Map;

public final class CaramelSyrupDecorator extends CoffeeDecorator {
    public CaramelSyrupDecorator(Coffee base) {
        super(base);
    }

    protected Recipe addition() {
        return new Recipe("Caramel", 20, Map.of("caramel", 1));
    }
}
