package com.systemdesign.lld.restaurant;

import java.util.ArrayList;
import java.util.List;

class OrderItem {
    private final MenuItem menuItem;
    private final Order order;
    private final int quantity;
    private OrderItemState state;
    private final List<OrderObserver> observers = new ArrayList<>();

    public OrderItem(MenuItem menuItem, Order order, int quantity) {
        this.menuItem = menuItem;
        this.order = order;
        this.quantity = quantity;
        this.state = new OrderedState();
    }

    public void nextState() {
        state.next(this);
    }

    public void setState(OrderItemState state) {
        this.state = state;
        System.out.println("Item '" + menuItem.getName() + "' state changed to: " + state.getStatus());
    }

    public void addObserver(OrderObserver observer) {
        observers.add(observer);
    }

    public void notifyObservers() {
        new ArrayList<>(observers).forEach(observer -> observer.update(this));
    }

    public MenuItem getMenuItem() { return menuItem; }
    public Order getOrder() { return order; }
    public int getQuantity() { return quantity; }
}
