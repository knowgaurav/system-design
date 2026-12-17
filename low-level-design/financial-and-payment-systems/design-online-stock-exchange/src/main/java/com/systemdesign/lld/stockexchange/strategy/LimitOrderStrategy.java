package com.systemdesign.lld.stockexchange;

class LimitOrderStrategy implements ExecutionStrategy {
    @Override
    public boolean canExecute(Order order, double marketPrice) {
        if (order.getTransactionType() == TransactionType.BUY) {

            return marketPrice <= order.getPrice();
        } else {

            return marketPrice >= order.getPrice();
        }
    }
}
