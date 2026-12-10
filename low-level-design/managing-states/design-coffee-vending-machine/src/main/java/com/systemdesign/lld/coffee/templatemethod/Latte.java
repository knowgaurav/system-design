package com.systemdesign.lld.coffee.templatemethod;

import com.systemdesign.lld.coffee.extensions.Recipe;
import com.systemdesign.lld.coffee.factory.CoffeeFactory;

public final class Latte extends Coffee {
    public Recipe recipe() {
        return CoffeeFactory.latte();
    }
}
