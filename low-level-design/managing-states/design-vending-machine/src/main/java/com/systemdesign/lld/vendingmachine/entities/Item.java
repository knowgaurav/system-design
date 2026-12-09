package com.systemdesign.lld.vendingmachine.entities;

public record Item(String name, int price) {
    public Item {
        if (name.isBlank() || price <= 0) {
            throw new IllegalArgumentException();
        }
    }
}
