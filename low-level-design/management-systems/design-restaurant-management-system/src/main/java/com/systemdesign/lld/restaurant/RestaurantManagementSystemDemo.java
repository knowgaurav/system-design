package com.systemdesign.lld.restaurant;

import com.systemdesign.lld.restaurant.decorators.ServiceChargeDecorator;
import com.systemdesign.lld.restaurant.decorators.TaxDecorator;
import com.systemdesign.lld.restaurant.extensions.Discount;
import com.systemdesign.lld.restaurant.extensions.Dish;
import com.systemdesign.lld.restaurant.models.BaseBill;
import com.systemdesign.lld.restaurant.models.Chef;
import com.systemdesign.lld.restaurant.models.Order;
import com.systemdesign.lld.restaurant.models.OrderItem;
import com.systemdesign.lld.restaurant.models.Waiter;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class RestaurantManagementSystemDemo {
    public static void main(String[] args) throws Exception {
        var room = new RestaurantManagementSystemFacade(Map.of(1, 4), Discount.LOYALTY);
        var table = room.book("Ash", 2, Instant.EPOCH, Instant.MAX);
        room.arrive(table, Instant.EPOCH);
        var meal = new Dish("Soup", 501);
        room.menu(meal, Map.of("peas", 2));
        room.supply("peas", 2);
        room.order(1, meal);
        room.serve(1);
        System.out.println(room.split(1, 100, 2));

        var item = new OrderItem(meal);
        var chef = new Chef("Lea");
        chef.prepare(item);
        chef.ready(item);
        new Waiter("Sam").serve(item);
        var bill = new Order(1, List.of(item)).bill();
        System.out.println(
                new TaxDecorator(new ServiceChargeDecorator(new BaseBill(bill))).total());
    }
}
