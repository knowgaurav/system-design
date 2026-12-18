package com.systemdesign.lld.shoppingcart.strategies;

import com.systemdesign.lld.shoppingcart.models.CartItem;

import java.util.List;

public record FlatAmountDiscountStrategy(long amount) implements DiscountStrategy {
    public long saving(long total, List<CartItem> items) {
        return Math.min(amount, total);
    }
}
