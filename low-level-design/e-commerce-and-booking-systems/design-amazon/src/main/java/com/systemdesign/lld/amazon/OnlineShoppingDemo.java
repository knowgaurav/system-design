package com.systemdesign.lld.amazon;

import java.util.Map;

public final class OnlineShoppingDemo {
    public static void main(String[] args) throws Exception {
        var market = new OnlineShoppingSystem();
        market.list("pen", 80, 5, "writing");
        market.list("pencil", 25, 10, "writing");
        System.out.println(market.purchase("A", Map.of("pen", 1), true, price -> true));
        System.out.println(market.suggest("A"));
    }
}
