package com.systemdesign.lld.amazon;

interface OrderState {
    void ship(Order order);
    void deliver(Order order);
    void cancel(Order order);
}
