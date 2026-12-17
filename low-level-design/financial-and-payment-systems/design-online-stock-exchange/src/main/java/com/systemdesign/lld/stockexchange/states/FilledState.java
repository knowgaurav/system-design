package com.systemdesign.lld.stockexchange;

class FilledState implements OrderState {
    @Override
    public void cancel(Order order) {
        System.out.println("Cannot cancel a filled order.");
    }
}
