package com.systemdesign.lld.restaurant;

class PreparingState implements OrderItemState {
    @Override
    public void next(OrderItem item) {

        item.setState(new ReadyForPickupState());
        item.notifyObservers();
    }

    @Override
    public String getStatus() { return "PREPARING"; }
}
