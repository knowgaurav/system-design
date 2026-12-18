package com.systemdesign.lld.shoppingcart;

class CartItem {
    private final Product product;
    private int quantity;
    private final double priceAtAddition;

    CartItem(Product product, int quantity, double priceAtAddition) {
        this.product = product;
        this.quantity = quantity;
        this.priceAtAddition = priceAtAddition;
    }

    double getSubtotal() {
        return quantity * priceAtAddition;
    }

    Product getProduct() { return product; }
    int getQuantity() { return quantity; }
    void setQuantity(int quantity) { this.quantity = quantity; }
    double getPriceAtAddition() { return priceAtAddition; }
}
