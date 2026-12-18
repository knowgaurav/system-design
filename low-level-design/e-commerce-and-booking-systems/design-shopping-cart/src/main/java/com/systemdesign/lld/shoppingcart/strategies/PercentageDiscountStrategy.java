package com.systemdesign.lld.shoppingcart.strategies;

import com.systemdesign.lld.shoppingcart.exceptions.CartException;
import com.systemdesign.lld.shoppingcart.models.CartItem;

import java.util.List;

public record PercentageDiscountStrategy(int percent) implements DiscountStrategy {
    public PercentageDiscountStrategy {
        if (percent < 0 || percent > 100) {
            throw new CartException("Invalid percent");
        }
    }

    public long saving(long total, List<CartItem> items) {
        return total / 100 * percent + total % 100 * percent / 100;
    }
}
