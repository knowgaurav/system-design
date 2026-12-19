package com.systemdesign.lld.amazon;

public class MarketplaceTest {
    public static void main(String[] args) throws Exception {
        if (!MarketplaceTest.class.desiredAssertionStatus()) throw new IllegalStateException("Run with -ea");
        var cart = new ShoppingCart();
        var item = new Product.Builder("Book", 20).build();
        cart.addItem(item, 3);
        assert cart.calculateTotal() == 60;
        cart.clearCart();
        assert cart.calculateTotal() == 0;
        System.out.println("Passed — Basket totals and clearing");
    }
}
