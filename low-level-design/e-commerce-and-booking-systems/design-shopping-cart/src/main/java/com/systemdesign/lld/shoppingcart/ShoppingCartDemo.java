package com.systemdesign.lld.shoppingcart;

import com.systemdesign.lld.shoppingcart.models.Product;
import com.systemdesign.lld.shoppingcart.strategies.FlatAmountDiscountStrategy;
import com.systemdesign.lld.shoppingcart.strategies.PercentageDiscountStrategy;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

public final class ShoppingCartDemo {
    public static void main(String[] args) throws Exception {
        var session = new ShoppingCartService(Instant.EPOCH, Duration.ofHours(1));
        session.add(new Product("Tea", 100), 3, Instant.EPOCH);
        session.coupon("TEN", new PercentageDiscountStrategy(10));
        session.coupon("SAVE", new FlatAmountDiscountStrategy(20));
        System.out.println(
                "Total after coupons = " + session.checkout(List.of("TEN", "SAVE"), Instant.EPOCH));
    }
}
