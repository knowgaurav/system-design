package com.systemdesign.lld.shoppingcart;

public class ShoppingCartTest {
    public static void main(String[] args) throws Exception {
        if (!ShoppingCartTest.class.desiredAssertionStatus()) throw new IllegalStateException("Run with -ea");
        var cart = new Cart("C", new Customer("U", "A", "a@example.test"));
        var item = new Product("P", "Book", 50, ProductCategory.BOOKS, 5);
        cart.addItem(item, 2);
        assert cart.getSubtotal() == 100;
        cart.applyDiscount(new PercentageDiscountStrategy(10));
        assert cart.getTotal() == 90;
        System.out.println("Passed — Item quantities and discount");
    }
}
