package com.systemdesign.lld.shoppingcart.models;

public record CartItem(Product product, int quantity) {
    public CartItem {
        if (quantity < 1) {
            throw new IllegalArgumentException("Invalid quantity");
        }
    }

    public long total() {
        return Math.multiplyExact(product.cents(), quantity);
    }
}
