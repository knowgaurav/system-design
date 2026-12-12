package com.systemdesign.lld.restaurant;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

class RestaurantManagementSystemFacade {

    private static final RestaurantManagementSystemFacade INSTANCE = new RestaurantManagementSystemFacade();
    private final Restaurant restaurant = Restaurant.getInstance();
    private final AtomicInteger orderIdCounter;
    private final Map<Integer, Order> orders;

    private RestaurantManagementSystemFacade() {
        this.orderIdCounter = new AtomicInteger(1);
        this.orders = new HashMap<>();
    }

    public static RestaurantManagementSystemFacade getInstance() {
        return INSTANCE;
    }

    public Table addTable(int id, int capacity) {
        Table table = new Table(id, capacity);
        restaurant.addTable(table);
        return table;
    }

    public Waiter addWaiter(String id, String name) {
        Waiter waiter = new Waiter(id, name);
        restaurant.addWaiter(waiter);
        return waiter;
    }

    public Chef addChef(String id, String name) {
        Chef chef = new Chef(id, name);
        restaurant.addChef(chef);
        return chef;
    }

    public MenuItem addMenuItem(String id, String name, double price) {
        MenuItem item = new MenuItem(id, name, price);
        restaurant.getMenu().addItem(item);
        return item;
    }

    public Order takeOrder(int tableId, String waiterId, List<String> menuItemIds) {
        Waiter waiter = restaurant.getWaiter(waiterId);
        if (waiter == null) {
            throw new IllegalArgumentException("Invalid waiter ID.");
        }
        Table table = restaurant.getTable(tableId);
        if (table == null) {
            throw new IllegalArgumentException("Invalid table ID.");
        }

        if (table.getStatus() != TableStatus.AVAILABLE) {
            throw new IllegalStateException("Table " + tableId + " is not available.");
        }
        table.setStatus(TableStatus.OCCUPIED);
        System.out.println("Table " + tableId + " is now OCCUPIED.");

        Chef chef = restaurant.getChefs().stream().findFirst()
                .orElseThrow(() -> new IllegalStateException("No chefs available."));

        Order order = new Order(orderIdCounter.getAndIncrement(), tableId);

        List<String> distinctIds = new ArrayList<>();
        Map<String, Integer> counts = new HashMap<>();
        for (String itemId : menuItemIds) {
            if (!counts.containsKey(itemId)) {
                distinctIds.add(itemId);
            }
            counts.merge(itemId, 1, Integer::sum);
        }
        for (String itemId : distinctIds) {
            MenuItem menuItem = restaurant.getMenu().getItem(itemId);
            OrderItem orderItem = new OrderItem(menuItem, order, counts.get(itemId));

            orderItem.addObserver(waiter);
            order.addItem(orderItem);
        }
        orders.put(order.getOrderId(), order);

        chef.prepareOrder(order);

        return order;
    }

    public void markItemsAsReady(int orderId) {
        Order order = orders.get(orderId);
        if (order == null) {
            throw new IllegalArgumentException("Invalid order ID.");
        }
        System.out.println("\nChef has finished preparing order " + order.getOrderId());

        order.getOrderItems().forEach(OrderItem::nextState);
    }

    public void serveOrder(String waiterId, int orderId) {
        Order order = orders.get(orderId);
        if (order == null) {
            throw new IllegalArgumentException("Invalid order ID.");
        }
        Waiter waiter = restaurant.getWaiter(waiterId);
        if (waiter == null) {
            throw new IllegalArgumentException("Invalid waiter ID.");
        }
        waiter.serveOrder(order);
    }

    public Bill generateBill(int orderId, double taxRate, double serviceCharge) {
        Order order = orders.get(orderId);
        if (order == null) {
            throw new IllegalArgumentException("Invalid order ID.");
        }

        BillComponent billComponent = new BaseBill(order);
        billComponent = new TaxDecorator(billComponent, taxRate);
        billComponent = new ServiceChargeDecorator(billComponent, serviceCharge);

        Table table = restaurant.getTable(order.getTableId());
        if (table != null) {
            table.setStatus(TableStatus.AVAILABLE);
            System.out.println("Table " + order.getTableId() + " is now AVAILABLE.");
        }

        return new Bill(billComponent);
    }
}
