package com.systemdesign.lld.stockexchange;

class FailedState implements OrderState {
    @Override
    public void cancel(Order order) {
        System.out.println("Cannot cancel a failed order.");
    }
}
