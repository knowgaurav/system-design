package com.systemdesign.lld.restaurant;

class Waiter extends Staff implements OrderObserver {
    public Waiter(String id, String name) {
        super(id, name);
    }

    public void serveOrder(Order order) {
        System.out.println("Waiter " + name + " is serving order " + order.getOrderId());

        order.getOrderItems().forEach(OrderItem::nextState);
    }

    @Override
    public void update(OrderItem item) {
        System.out.println(">>> WAITER " + name + " NOTIFIED: Item '" +
                item.getMenuItem().getName() + "' (x" + item.getQuantity() + ") for table " +
                item.getOrder().getTableId() + " is READY FOR PICKUP.");
    }
}
