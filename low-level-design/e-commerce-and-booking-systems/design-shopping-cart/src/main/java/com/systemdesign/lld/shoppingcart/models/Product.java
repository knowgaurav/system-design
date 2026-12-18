package com.systemdesign.lld.shoppingcart.models;

public record Product(String sku, long cents) {
    public Product {
        if (sku.isBlank() || cents < 0) {
            throw new IllegalArgumentException("Invalid product");
        }
    }
}
