package com.systemdesign.lld.stockexchange.strategy;

import com.systemdesign.lld.stockexchange.enums.TransactionType;
import com.systemdesign.lld.stockexchange.models.Order;

public final class LimitOrderStrategy implements ExecutionStrategy {
    public boolean matches(Order o, long p) {
        return o.side() == TransactionType.BUY ? p <= o.limit() : p >= o.limit();
    }
}
