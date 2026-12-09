package com.systemdesign.lld.vendingmachine;

public class VendingMachineTest {
    public static void main(String[] args) throws Exception {
        if (!VendingMachineTest.class.desiredAssertionStatus()) throw new IllegalStateException("Run with -ea");
        var inventory = new Inventory();
        inventory.addItem("A", new Item("A", "Tea", 10), 1);
        assert inventory.isAvailable("A");
        inventory.reduceStock("A");
        assert !inventory.isAvailable("A");
        System.out.println("Passed — Last item and empty stock");
    }
}
