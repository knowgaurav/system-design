package com.systemdesign.lld.amazon;

import java.util.List;
import java.util.stream.Collectors;

class OrderService {
    private final InventoryService inventoryService;

    public OrderService(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    public Order createOrder(Customer customer, ShoppingCart cart) {
        List<OrderLineItem> orderItems = cart.getItems().values().stream()
                .map(cartItem -> new OrderLineItem(
                        cartItem.getProduct().getId(),
                        cartItem.getProduct().getName(),
                        cartItem.getQuantity(),
                        cartItem.getProduct().getPrice()))
                .collect(Collectors.toList());

        inventoryService.updateStockForOrder(orderItems);

        return new Order(customer, orderItems, customer.getShippingAddress(), cart.calculateTotal());
    }
}
