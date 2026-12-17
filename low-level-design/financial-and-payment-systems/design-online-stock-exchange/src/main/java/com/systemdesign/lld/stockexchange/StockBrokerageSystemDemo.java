package com.systemdesign.lld.stockexchange;

import com.systemdesign.lld.stockexchange.builder.OrderBuilder;

public final class StockBrokerageSystemDemo {
    public static void main(String[] args) throws Exception {
        var broker = new StockBrokerageSystem();
        var account = broker.open("A", 1000);
        broker.watch("XYZ", 100, (s, p) -> System.out.println(s + " reached " + p));
        broker.quote("XYZ", 100);
        broker.place(new OrderBuilder("A", "XYZ").buy(4).build());
        broker.place(new OrderBuilder("A", "XYZ").sell(2).stop(90).build());
        broker.quote("XYZ", 85);
        System.out.println("Realized = " + account.realized());
    }
}
