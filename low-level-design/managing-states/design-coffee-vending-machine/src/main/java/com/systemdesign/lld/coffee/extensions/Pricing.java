package com.systemdesign.lld.coffee.extensions;

@FunctionalInterface
public interface Pricing {
    int price(Recipe drink);

    Pricing STANDARD = Recipe::price;

    static Pricing discount(int percent) {
        if (percent < 0 || percent > 99) {
            throw new IllegalArgumentException();
        }
        return drink -> Math.max(1, (int) ((long) drink.price() * (100 - percent) / 100));
    }
}
