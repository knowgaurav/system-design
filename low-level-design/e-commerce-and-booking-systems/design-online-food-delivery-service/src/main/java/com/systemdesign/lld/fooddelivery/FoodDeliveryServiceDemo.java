package com.systemdesign.lld.fooddelivery;

import java.util.Map;

public final class FoodDeliveryServiceDemo {
    public static void main(String[] args) throws Exception {
        var shop = new FoodDeliveryService();
        shop.menu("Deli", Map.of("Rice", 250));
        shop.supply("Deli", "Rice", 1);
        var order = shop.place("A", "Deli", Map.of("Rice", 1), 3);
        System.out.println("Food and delivery = " + order.total());
    }
}
