package com.systemdesign.lld.shoppingcart;

import java.util.List;

interface DiscountStrategy {
    double calculateDiscount(List<CartItem> items);
    String getDescription();
    DiscountType getType();
}
