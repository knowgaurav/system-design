package com.systemdesign.lld.stockexchange;

class MarketOrderStrategy implements ExecutionStrategy {
    @Override
    public boolean canExecute(Order order, double marketPrice) {
        return true;
    }
}
