package com.systemdesign.lld.stockexchange.strategy;

import com.systemdesign.lld.stockexchange.models.Order;

@FunctionalInterface
public interface ExecutionStrategy {
    boolean matches(Order order, long price);
}
