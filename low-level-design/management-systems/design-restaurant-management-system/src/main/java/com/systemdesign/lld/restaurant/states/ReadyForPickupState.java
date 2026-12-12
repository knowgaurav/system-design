package com.systemdesign.lld.restaurant;

class ReadyForPickupState implements OrderItemState {
    @Override
    public void next(OrderItem item) {
        item.setState(new ServedState());
    }

    @Override
    public String getStatus() { return "READY_FOR_PICKUP"; }
}
