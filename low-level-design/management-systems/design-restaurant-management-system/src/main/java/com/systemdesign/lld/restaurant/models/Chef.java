package com.systemdesign.lld.restaurant;

class Chef extends Staff {
    public Chef(String id, String name) {
        super(id, name);
    }

    public void prepareOrder(Order order) {
        System.out.println("Chef " + name + " received order " + order.getOrderId() + " and is starting preparation.");

        order.getOrderItems().forEach(OrderItem::nextState);
    }
}
