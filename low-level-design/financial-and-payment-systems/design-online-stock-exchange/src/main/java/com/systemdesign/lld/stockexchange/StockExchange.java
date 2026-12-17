package com.systemdesign.lld.stockexchange;

import com.systemdesign.lld.stockexchange.models.OrderBook;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class StockExchange {
    private final Map<String, OrderBook> books = new ConcurrentHashMap<>();

    public OrderBook book(String symbol) {
        return books.computeIfAbsent(symbol, k -> new OrderBook());
    }
}
