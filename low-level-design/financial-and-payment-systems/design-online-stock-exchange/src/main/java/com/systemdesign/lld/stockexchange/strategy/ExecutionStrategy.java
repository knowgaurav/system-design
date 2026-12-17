package com.systemdesign.lld.stockexchange;

interface ExecutionStrategy {
    boolean canExecute(Order order, double marketPrice);
}
