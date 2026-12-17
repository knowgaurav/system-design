package com.systemdesign.lld.stockexchange.strategy;

import com.systemdesign.lld.stockexchange.models.Order;

public final class MarketOrderStrategy implements ExecutionStrategy {
    public boolean matches(Order o, long p) {
        return p > 0;
    }
}
