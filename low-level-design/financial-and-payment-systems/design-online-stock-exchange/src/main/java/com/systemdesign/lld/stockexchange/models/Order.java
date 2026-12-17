package com.systemdesign.lld.stockexchange.models;

import com.systemdesign.lld.stockexchange.enums.OrderType;
import com.systemdesign.lld.stockexchange.enums.TransactionType;

public record Order(
        String user, String symbol, TransactionType side, int units, long limit, long stop) {
    public Order {
        if (units <= 0 || limit < 0 || stop < 0 || side == null || symbol.isBlank()) {
            throw new IllegalArgumentException();
        }
    }

    public Order triggered() {
        return new Order(user, symbol, side, units, limit, 0);
    }

    public OrderType type() {
        if (stop > 0) {
            return limit == 0 ? OrderType.STOP_LOSS : OrderType.STOP_LIMIT;
        }
        return limit == 0 ? OrderType.MARKET : OrderType.LIMIT;
    }
}
