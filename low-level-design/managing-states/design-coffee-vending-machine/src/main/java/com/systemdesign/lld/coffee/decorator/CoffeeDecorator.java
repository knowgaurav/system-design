package com.systemdesign.lld.coffee.decorator;

import com.systemdesign.lld.coffee.extensions.Drink;
import com.systemdesign.lld.coffee.extensions.Recipe;
import com.systemdesign.lld.coffee.templatemethod.Coffee;

public abstract class CoffeeDecorator extends Coffee {
    private final Coffee base;

    protected CoffeeDecorator(Coffee base) {
        this.base = base;
    }

    protected abstract Recipe addition();

    public final Recipe recipe() {
        return Drink.add(base.recipe(), addition());
    }
}
