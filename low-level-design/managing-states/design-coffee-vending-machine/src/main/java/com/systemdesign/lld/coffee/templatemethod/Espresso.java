package com.systemdesign.lld.coffee.templatemethod;

import com.systemdesign.lld.coffee.extensions.Recipe;
import com.systemdesign.lld.coffee.factory.CoffeeFactory;

public final class Espresso extends Coffee {
    public Recipe recipe() {
        return CoffeeFactory.espresso();
    }
}
