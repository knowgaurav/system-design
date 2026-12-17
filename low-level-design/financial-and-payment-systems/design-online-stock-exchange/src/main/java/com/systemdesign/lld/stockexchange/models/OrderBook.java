package com.systemdesign.lld.stockexchange;

import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

class OrderBook {
    private final String symbol;
    private final List<Order> buyOrders = new CopyOnWriteArrayList<>();
    private final List<Order> sellOrders = new CopyOnWriteArrayList<>();

    public OrderBook(String symbol) {
        this.symbol = symbol;
    }

    public String getSymbol() { return symbol; }

    public void addBuyOrder(Order order) { buyOrders.add(order); }
    public void addSellOrder(Order order) { sellOrders.add(order); }

    public void removeOrder(Order order) {
        buyOrders.remove(order);
        sellOrders.remove(order);
    }

    public Order getBestBuy() {
        return buyOrders.stream()
                .filter(OrderBook::isActive)
                .max(Comparator.comparingDouble(o -> o.getType() == OrderType.MARKET ? Double.MAX_VALUE : o.getPrice()))
                .orElse(null);
    }

    public Order getBestSell() {
        return sellOrders.stream()
                .filter(OrderBook::isActive)
                .min(Comparator.comparingDouble(o -> o.getType() == OrderType.MARKET ? 0.0 : o.getPrice()))
                .orElse(null);
    }

    private static boolean isActive(Order order) {
        return order.getStatus() == OrderStatus.OPEN || order.getStatus() == OrderStatus.PARTIALLY_FILLED;
    }
}
