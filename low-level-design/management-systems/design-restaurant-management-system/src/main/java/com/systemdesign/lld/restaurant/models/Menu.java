package com.systemdesign.lld.restaurant.models;

import com.systemdesign.lld.restaurant.extensions.Dish;

import java.util.List;

public record Menu(List<MenuItem> items) {
    public Menu {
        items = List.copyOf(items);
    }

    public List<Dish> category(String name) {
        return items.stream().filter(i -> i.category().equals(name)).map(MenuItem::dish).toList();
    }
}
