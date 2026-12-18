package com.systemdesign.lld.shoppingcart.strategies;

import com.systemdesign.lld.shoppingcart.exceptions.CartException;
import com.systemdesign.lld.shoppingcart.models.CartItem;

import java.util.List;

public record BuyXGetYFreeStrategy(int buy, int free) implements DiscountStrategy {
    public BuyXGetYFreeStrategy {
        if (buy < 1 || free < 1) {
            throw new CartException("Invalid bundle");
        }
    }

    public long saving(long total, List<CartItem> items) {
        return Math.min(
                total,
                items.stream()
                        .mapToLong(
                                i ->
                                        i.quantity()
                                                / (buy + (long) free)
                                                * free
                                                * i.product().cents())
                        .sum());
    }
}
