package com.systemdesign.lld.stockexchange.extensions;

import com.systemdesign.lld.stockexchange.enums.OrderStatus;
import com.systemdesign.lld.stockexchange.models.Trade;

import java.util.List;

public record Execution(long orderId, int remaining, List<Trade> trades) {
    public Execution {
        trades = List.copyOf(trades);
    }

    public OrderStatus status() {
        return remaining == 0
                ? OrderStatus.FILLED
                : trades.isEmpty() ? OrderStatus.OPEN : OrderStatus.PARTIALLY_FILLED;
    }
}
