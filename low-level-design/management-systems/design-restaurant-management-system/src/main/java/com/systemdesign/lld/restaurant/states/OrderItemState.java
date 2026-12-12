package com.systemdesign.lld.restaurant.states;

public interface OrderItemState {
    String name();

    boolean allows(OrderItemState next);
}
