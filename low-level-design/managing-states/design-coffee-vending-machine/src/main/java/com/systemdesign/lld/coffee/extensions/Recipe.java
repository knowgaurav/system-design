package com.systemdesign.lld.coffee.extensions;

import java.util.Map;

public record Recipe(String name, int price, Map<String, Integer> ingredients) {
    public Recipe {
        ingredients = Map.copyOf(ingredients);
        if (name.isBlank()
                || price < 1
                || ingredients.isEmpty()
                || ingredients.values().stream().anyMatch(n -> n < 1)) {
            throw new IllegalArgumentException("Invalid recipe");
        }
    }
}
