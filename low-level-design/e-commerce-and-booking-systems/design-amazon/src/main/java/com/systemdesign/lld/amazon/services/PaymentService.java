package com.systemdesign.lld.amazon.services;

import com.systemdesign.lld.amazon.OnlineShoppingSystem;
import com.systemdesign.lld.amazon.models.Order;
import com.systemdesign.lld.amazon.models.ShoppingCart;
import com.systemdesign.lld.amazon.strategies.PaymentStrategy;

public record PaymentService(PaymentStrategy strategy) {
    public Order pay(ShoppingCart cart, OnlineShoppingSystem shop, String user) {
        return cart.pay(user, shop, false, strategy);
    }
}
