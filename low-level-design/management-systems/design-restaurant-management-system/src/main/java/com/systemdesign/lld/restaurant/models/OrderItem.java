package com.systemdesign.lld.restaurant.models;

import com.systemdesign.lld.restaurant.extensions.Dish;
import com.systemdesign.lld.restaurant.observer.OrderObserver;
import com.systemdesign.lld.restaurant.states.OrderItemState;
import com.systemdesign.lld.restaurant.states.OrderedState;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public final class OrderItem {
    private final Dish dish;
    private OrderItemState state = new OrderedState();
    private final List<OrderObserver> observers = new CopyOnWriteArrayList<>();

    public OrderItem(Dish dish) {
        this.dish = dish;
    }

    public Dish dish() {
        return dish;
    }

    public synchronized OrderItemState state() {
        return state;
    }

    public void observe(OrderObserver observer) {
        observers.add(observer);
    }

    public void advance(OrderItemState next) {
        synchronized (this) {
            if (!state.allows(next)) {
                throw new IllegalStateException();
            }
            state = next;
        }
        observers.forEach(o -> o.changed(this));
    }
}
