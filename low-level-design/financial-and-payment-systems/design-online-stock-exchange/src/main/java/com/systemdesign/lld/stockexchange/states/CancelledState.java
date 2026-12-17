package com.systemdesign.lld.stockexchange;

class CancelledState implements OrderState {
    @Override
    public void cancel(Order order) {
        System.out.println("Order is already cancelled.");
    }
}
