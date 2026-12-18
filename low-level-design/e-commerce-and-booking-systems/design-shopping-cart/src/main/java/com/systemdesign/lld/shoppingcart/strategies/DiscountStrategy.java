package com.systemdesign.lld.shoppingcart.strategies;

import com.systemdesign.lld.shoppingcart.models.CartItem;

import java.util.List;

@FunctionalInterface
public interface DiscountStrategy {
    long saving(long subtotal, List<CartItem> items);
}
