package com.systemdesign.lld.restaurant.extensions;

@FunctionalInterface
public interface Discount {
    long total(long subtotal, int points);

    Discount NONE = (amount, points) -> amount;
    Discount LOYALTY = (amount, points) -> points >= 100 ? amount - amount / 10 : amount;
}
