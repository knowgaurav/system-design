package com.systemdesign.lld.restaurant.models;

import com.systemdesign.lld.restaurant.extensions.Dish;

import java.util.List;

public record Bill(int table, List<Dish> dishes) {
    public Bill {
        dishes = List.copyOf(dishes);
    }

    public long total() {
        return dishes.stream().mapToLong(Dish::price).sum();
    }
}
