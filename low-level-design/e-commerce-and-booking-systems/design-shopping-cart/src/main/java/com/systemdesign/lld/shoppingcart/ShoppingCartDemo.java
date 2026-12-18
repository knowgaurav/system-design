package com.systemdesign.lld.shoppingcart;

public class ShoppingCartDemo {
    public static void main(String[] args) {
        System.out.println("=== Shopping Cart Demo ===\n");

        ShoppingCartService service = ShoppingCartService.getInstance();
        Customer customer = new Customer("CUST-1", "Alice", "alice@example.com");

        Product laptop = new Product("P1", "Laptop", 1200.00, ProductCategory.ELECTRONICS, 3);
        Product book = new Product("P2", "Clean Code", 40.00, ProductCategory.BOOKS, 10);
        Product headphones = new Product("P3", "Headphones", 150.00, ProductCategory.ELECTRONICS, 5);

        Cart cart = service.createCart(customer);
        System.out.println("Created cart " + cart.getId() + " for " + customer.getName());

        cart.addObserver(new CartEventLogger());

        cart.addItem(laptop, 1);
        cart.addItem(book, 2);
        cart.addItem(headphones, 1);

        System.out.println("\nSubtotal: $" + String.format("%.2f", cart.getSubtotal()));

        cart.applyDiscount(new PercentageDiscountStrategy(10));
        System.out.println("Applied discount: 10% off");
        System.out.println("Total after discount: $" + String.format("%.2f", cart.getTotal()));

        cart.applyDiscount(new FlatAmountDiscountStrategy(100));
        System.out.println("\nSwitched discount: $100 off");
        System.out.println("Total after discount: $" + String.format("%.2f", cart.getTotal()));

        System.out.println("\nChecking out...");
        cart.checkout();
        System.out.println("Cart status: " + cart.getStatus());

        try {
            cart.addItem(book, 1);
        } catch (CartException e) {
            System.out.println("Expected error: " + e.getMessage());
        }

        System.out.println("\n=== Demo Complete ===");
    }
}
