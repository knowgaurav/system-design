package com.systemdesign.lld.fooddelivery.models;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public record Menu(List<MenuItem> items) {
    public Menu {
        items = List.copyOf(items);
    }

    public Map<String, Integer> prices() {
        return items.stream().collect(Collectors.toMap(MenuItem::name, MenuItem::price));
    }
}
