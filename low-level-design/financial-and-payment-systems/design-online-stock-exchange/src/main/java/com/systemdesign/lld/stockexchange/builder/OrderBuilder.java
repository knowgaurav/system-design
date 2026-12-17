package com.systemdesign.lld.stockexchange.builder;

import com.systemdesign.lld.stockexchange.enums.TransactionType;
import com.systemdesign.lld.stockexchange.models.Order;

public final class OrderBuilder {
    private final String user, symbol;
    private TransactionType side;
    private int units;
    private long limit, stop;

    public OrderBuilder(String user, String symbol) {
        this.user = user;
        this.symbol = symbol;
    }

    public OrderBuilder buy(int n) {
        side = TransactionType.BUY;
        units = n;
        return this;
    }

    public OrderBuilder sell(int n) {
        side = TransactionType.SELL;
        units = n;
        return this;
    }

    public OrderBuilder limit(long price) {
        limit = price;
        return this;
    }

    public OrderBuilder stop(long trigger) {
        stop = trigger;
        return this;
    }

    public Order build() {
        return new Order(user, symbol, side, units, limit, stop);
    }
}
