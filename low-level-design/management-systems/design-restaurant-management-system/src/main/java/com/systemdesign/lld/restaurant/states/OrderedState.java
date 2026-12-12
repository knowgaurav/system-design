package com.systemdesign.lld.restaurant;

class OrderedState implements OrderItemState {
    @Override
    public void next(OrderItem item) {
        item.setState(new PreparingState());
    }

    @Override
    public String getStatus() { return "ORDERED"; }
}
