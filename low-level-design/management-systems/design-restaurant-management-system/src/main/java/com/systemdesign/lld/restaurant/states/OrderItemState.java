package com.systemdesign.lld.restaurant;

interface OrderItemState {
    void next(OrderItem item);
    String getStatus();
}
