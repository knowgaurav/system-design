package com.systemdesign.lld.restaurant.extensions;

public record Dish(String name, int price) {
    public Dish {
        if (name.isBlank() || price < 0) {
            throw new IllegalArgumentException("Invalid dish");
        }
    }
}
