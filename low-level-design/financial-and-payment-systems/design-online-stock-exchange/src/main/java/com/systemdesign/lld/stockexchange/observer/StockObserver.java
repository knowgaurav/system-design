package com.systemdesign.lld.stockexchange.observer;

@FunctionalInterface
public interface StockObserver {
    void price(String symbol, long price);
}
