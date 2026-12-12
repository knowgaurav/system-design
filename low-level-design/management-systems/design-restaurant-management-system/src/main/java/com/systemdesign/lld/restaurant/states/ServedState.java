package com.systemdesign.lld.restaurant;

class ServedState implements OrderItemState {
    @Override
    public void next(OrderItem item) {
        System.out.println("Item '" + item.getMenuItem().getName() + "' is already served. This is the final state.");
    }

    @Override
    public String getStatus() { return "SERVED"; }
}
