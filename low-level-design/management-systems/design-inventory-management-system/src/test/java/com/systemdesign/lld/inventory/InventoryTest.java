package com.systemdesign.lld.inventory;

public class InventoryTest {
    public static void main(String[] args) throws Exception {
        if (!InventoryTest.class.desiredAssertionStatus()) throw new IllegalStateException("Run with -ea");
        var site = new Warehouse("W", "North");
        site.addProduct(new Product("P", "Pen", Category.ELECTRONICS, 5));
        site.addStock("P", 3);
        site.removeStock("P", 2);
        try {
            site.removeStock("P", 2);
            throw new AssertionError("Sold unavailable stock");
        } catch (InventoryException expected) {
            assert site.getStock("P") == 1;
        }
        System.out.println("Passed — Stock removal and overdraft rejection");
    }
}
