package com.systemdesign.lld.coffee.extensions;

import java.util.HashMap;

public final class Drink {
    private Drink() {}

    public static Recipe add(Recipe base, Recipe topping) {
        var mix = new HashMap<>(base.ingredients());
        topping.ingredients().forEach((key, n) -> mix.merge(key, n, Math::addExact));
        return new Recipe(
                base.name() + " + " + topping.name(),
                Math.addExact(base.price(), topping.price()),
                mix);
    }
}
